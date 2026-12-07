package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.inbound.StartIndexingRun
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.CiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.ItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.RunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.VcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.BatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.Checkpoint
import at.ac.inso.busy.binocular.core.indexing.domain.CiCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.FactBatch
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.ItsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.KindSources
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildProgress
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildState
import at.ac.inso.busy.binocular.core.indexing.domain.ResetCode
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunLease
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.SourceKindProgress
import at.ac.inso.busy.binocular.core.indexing.domain.SourceSummary
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.countItems
import at.ac.inso.busy.binocular.core.indexing.domain.startOrder
import at.ac.inso.busy.binocular.core.project.application.port.outbound.ProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.Executor

/**
 * Begins an Indexing Run, returns the answer of the begin, and reads the Sources of the run in coroutines on the [Executor]
 * (ADR 0007, amendment of 2026-11-30; ADR 0009, decision 5). The run follows the sequence diagram of `indexing-run.md`, and
 * `indexing.md`, section "Reading the Sources": the run starts one coroutine for each Source, in the start order, and the Sources
 * then read in parallel. The number of threads of the [Executor] limits how many Sources read at the same time.
 *
 * Every read starts from no Checkpoint, so the run reads all history of each Source. The run does not react to a Call outcome,
 * renew its Run lease, end as Failed or Cancelled, derive Observed facts or rebuild the projections yet. A Call outcome of one
 * Source throws, and the exception stops the other Sources of the run between two batches, with no warning and no Run summary.
 */
class StartIndexingRunUseCase(
    private val projects: ProjectCatalog,
    private val registry: RunRegistry,
    private val factLog: FactLog,
    private val vcsSource: VcsSource,
    private val itsSource: ItsSource,
    private val ciSource: CiSource,
    private val clock: Clock,
    executor: Executor,
) : StartIndexingRun {
    // A SupervisorJob, so that the exception of one Indexing Run cancels no other Indexing Run of the scope.
    private val scope = CoroutineScope(SupervisorJob() + executor.asCoroutineDispatcher())

    override fun start(
        projectId: ProjectId,
        kinds: SelectedSourceKinds,
        mode: RunMode,
        window: IndexWindow?,
        resetCode: ResetCode?,
    ): RunStart {
        val project = projects.projects().find { it.id == projectId } ?: return RunStart.UnknownProject(projectId)
        val startedAt = clock.instant().truncatedTo(ChronoUnit.MILLIS)
        val lease = RunLease(startedAt, startedAt.plus(LEASE))
        val start = registry.beginIndexingRun(projectId, kinds, mode, window, resetCode, lease)
        if (start is RunStart.Started) {
            val run = Run(project, start.runId, startOrder(project, kinds), window ?: IndexWindow.AllHistory, startedAt, lease)
            scope.launch { run.read() }
        }
        return start
    }

    /** One Indexing Run after its begin: what the run has read so far, and the reading itself. */
    private inner class Run(
        private val project: Project,
        private val runId: IndexingRunId,
        private val order: List<KindSources>,
        private val window: IndexWindow,
        private val startedAt: Instant,
        private val lease: RunLease,
    ) {
        // The Sources read in parallel, on several threads of the Executor. The lock guards the fields below, and lets one update
        // of the run snapshot out at a time, so that no update overtakes an earlier one.
        private val lock = Any()
        private val states = order.associateTo(LinkedHashMap()) { it.kind to KindState.WAITING }
        private val sourcesNotRead = order.associateTo(mutableMapOf()) { it.kind to it.sources.size }
        private val itemsRead = mutableMapOf<SourceKind, Long>()
        private val providerTotals = mutableMapOf<SourceId, Long>()
        private val warnings = mutableListOf<String>()

        suspend fun read() {
            updateSnapshot {
                order.filter { it.sources.isEmpty() }.forEach {
                    warnings += "Project ${project.id.value} holds no Source of the Source kind ${it.kind.name}"
                }
            }
            // `indexing.md`, section "Reading the Sources", rule 1: only the start follows the start order. awaitAll keeps the
            // start order, so the Run summary names the Sources in the start order, whichever Source ends first.
            val summaries = coroutineScope { order.flatMap { it.sources }.map { async { read(it) } }.awaitAll() }
            val kindsNotRead = synchronized(lock) { states.filterValues { it != KindState.DONE }.keys.toSet() }
            registry.finishIndexingRun(RunSummary(runId, RunEnd.COMPLETED, summaries, kindsNotRead, null))
        }

        /** Reads one Source to its end. A Source kind is reading from the start of its first Source to the end of its last Source. */
        private suspend fun read(source: Source): SourceSummary {
            updateSnapshot { states[source.kind] = KindState.READING }
            val counts = SourceCounts(source)
            when (source.kind) {
                SourceKind.VCS -> walk(counts)
                SourceKind.ITS -> readItems(counts, itsSource.read(source, runId, null, window)) { ItsCheckpoint(source.id, it) }
                SourceKind.CI -> readItems(counts, ciSource.read(source, runId, null, window)) { CiCheckpoint(source.id, it) }
            }
            val summary = SourceSummary.afterReading(source.id, window, counts.items, counts.factsByKind.toMap())
            updateSnapshot {
                warnings += summary.warnings
                val left = sourcesNotRead.getValue(source.kind) - 1
                sourcesNotRead[source.kind] = left
                if (left == 0) states[source.kind] = KindState.DONE
            }
            return summary
        }

        /** Walks each Ref; the Checkpoint of a Ref advances only after the whole Walk of the Ref is stored (`indexing.md`, invariant 6). */
        private suspend fun walk(counts: SourceCounts) {
            val source = counts.source
            for (head in vcsSource.refs(source).valueOf(source)) {
                vcsSource.walk(source, runId, head, null, window).use { batches ->
                    for (result in batches) {
                        val batch = result.valueOf(source)
                        val items = countItems(SourceKind.VCS, batch.facts, batch.commitStubs)
                        store(counts, FactBatch(project.id, batch.facts, batch.commitStubs, batch.blobs), items, null)
                    }
                }
                factLog.append(FactBatch(project.id, emptyList(), checkpoint = VcsCheckpoint(head.ref, head.head)), runId)
            }
        }

        /** Reads an ITS Source or a CI Source; each batch carries the Checkpoint of the point in time that the batch reached. */
        private suspend fun readItems(
            counts: SourceCounts,
            batches: BatchSequence<ItemBatch>,
            checkpoint: (Instant) -> Checkpoint,
        ) {
            val source = counts.source
            batches.use {
                for (result in it) {
                    val batch = result.valueOf(source)
                    val items = countItems(source.kind, batch.facts)
                    store(
                        counts,
                        FactBatch(project.id, batch.facts, checkpoint = checkpoint(batch.reachedUpTo)),
                        items,
                        batch.providerTotal
                    )
                }
            }
        }

        /** Appends one batch, updates the run snapshot, and then lets the other Sources of the run read. */
        private suspend fun store(
            counts: SourceCounts,
            batch: FactBatch,
            items: Long,
            providerTotal: Long?,
        ) {
            factLog.append(batch, runId)
            counts.add(items, batch.facts)
            updateSnapshot {
                itemsRead.merge(counts.source.kind, items, Long::plus)
                providerTotal?.let { providerTotals[counts.source.id] = it }
            }
            // The boundary between two batches (ADR 0009, decision 5): a cancelled coroutine stops here, and a Source waits here for
            // its turn when the Executor has fewer threads than the run has Sources.
            yield()
        }

        // Changes the fields under the lock, and sends the run snapshot under the same lock. The run ignores the answer until it
        // reacts to a Cancellation and to a lost Run lease.
        private fun updateSnapshot(change: () -> Unit) {
            synchronized(lock) {
                change()
                registry.updateSnapshot(snapshot(), lease)
            }
        }

        private fun snapshot(): RunSnapshot {
            val kinds =
                order.map { (kind, sources) ->
                    val state = states.getValue(kind)
                    val totals = sources.mapNotNull { providerTotals[it.id] }
                    val asOf = startedAt.takeIf { state == KindState.DONE }
                    SourceKindProgress(kind, state, itemsRead[kind] ?: 0, totals.takeIf { it.isNotEmpty() }?.sum(), asOf)
                }
            return RunSnapshot(ActiveWork.Run(runId), project.id, kinds, RebuildProgress(RebuildState.WAITING, 0, null), warnings.toList())
        }
    }

    /** What the run has read of one Source so far: the items it examined and the Facts it stored, by the kind of entity. */
    private class SourceCounts(
        val source: Source,
    ) {
        var items = 0L
            private set
        val factsByKind = mutableMapOf<EntityKind, Long>()

        fun add(
            items: Long,
            facts: List<Fact>,
        ) {
            this.items += items
            facts.forEach { factsByKind.merge(it.entity.kind, 1L, Long::plus) }
        }
    }

    // Until `core` reacts to a Call outcome (`indexing.md`, section "Reaction to a Call outcome"), a Call outcome stops the run.
    private fun <T> CallResult<T>.valueOf(source: Source): T =
        when (this) {
            is CallResult.Success -> value
            is CallResult.Failure -> error("Source ${source.id.value} answered with the Call outcome $outcome")
        }

    private companion object {
        /** The Run lease ends 2 min after its renewal (`CONTEXT.md`, Run lease). */
        val LEASE: Duration = Duration.ofMinutes(2)
    }
}
