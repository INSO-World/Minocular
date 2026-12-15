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
import at.ac.inso.busy.binocular.core.indexing.domain.RunControl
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.yield
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicReference

/**
 * Begins an Indexing Run, returns the answer of the begin, and reads the Sources of the run in coroutines on the [Executor]
 * (ADR 0007, amendment of 2026-11-30; ADR 0009, decision 5). The run follows the sequence diagram of `indexing-run.md`, and
 * `indexing.md`, section "Reading the Sources": the run starts one coroutine for each Source, in the start order, and the Sources
 * then read in parallel. The number of threads of the [Executor] limits how many Sources read at the same time. The run reads the
 * Index window that the begin answers.
 *
 * The run renews its Run lease once 30 s have passed since the last renewal, each time it updates the run snapshot (`CONTEXT.md`,
 * Run lease). When the answer to an update says that the Run lease is lost, the run stops, appends nothing more and finishes
 * nothing (ADR 0002, amendment "lost Run lease"). When the answer to an update says that a Cancellation is recorded, the run stops,
 * sends one last update in which each selected Source kind that holds a Source and is not done shows cancelled, and finishes as
 * Cancelled (`indexing.md`, section "Cancellation"). When a Call outcome and a Cancellation both stop the run, the first update that
 * records one of the two decides the end. An exception ends the run as Failed, also after a Call outcome or a Cancellation, and the
 * run throws the exception again (ADR 0007, row 3); after a lost Run lease, the run throws the exception again and finishes nothing.
 * When the coroutine of the run is cancelled, the run finishes nothing (ADR 0007, amendment of 2026-12-09). When one Source ends the
 * run, every other Source stops at its next boundary between two batches.
 *
 * Not built yet: every read starts from no Checkpoint, so the run reads all history of each Source in each [RunMode]. Every Call
 * outcome ends the run as Failed, with no wait and no retry (`indexing.md`, section "Reaction to a Call outcome"). The run derives
 * no Observed facts and rebuilds no projections.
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
        val lease = leaseRenewedAt(now())
        val start = registry.beginIndexingRun(projectId, kinds, mode, window, resetCode, lease)
        if (start is RunStart.Started) {
            val run = Run(project, start.runId, startOrder(project, kinds), start.window, lease)
            scope.launch { run.run() }
        }
        return start
    }

    private fun now(): Instant = clock.instant().truncatedTo(ChronoUnit.MILLIS)

    /** The Run lease that `core` renews at [now]: the lease ends 2 min after the renewal (`CONTEXT.md`, Run lease). */
    private fun leaseRenewedAt(now: Instant): RunLease = RunLease(now, now.plus(LEASE))

    /** One Indexing Run after its begin: what the run has read so far, and the reading itself. */
    private inner class Run(
        private val project: Project,
        private val runId: IndexingRunId,
        private val order: List<KindSources>,
        private val window: IndexWindow,
        private var lease: RunLease,
    ) {
        private val startedAt = lease.renewedAt

        // The Sources read in parallel, on several threads of the Executor. The lock guards the fields below and `lease`, and lets one
        // update of the run snapshot out at a time, so that no update overtakes an earlier one.
        private val lock = Any()
        private val states = order.associateTo(LinkedHashMap()) { it.kind to KindState.WAITING }
        private val sourcesNotRead = order.associateTo(mutableMapOf()) { it.kind to it.sources.size }
        private val itemsRead = mutableMapOf<SourceKind, Long>()
        private val providerTotals = mutableMapOf<SourceId, Long>()
        private val warnings = mutableListOf<String>()
        private val counts = mutableMapOf<SourceId, SourceCounts>()

        // The first reason to stop the run before every Source is read, set under the lock in the update of the run snapshot that
        // records the reason. Only a lost Run lease replaces an earlier reason. Each Source then stops before its next call.
        private var stop: Stop? = null

        // The first exception that ended a Source; each later one is attached to it as suppressed. It stops every other Source.
        private val sourceFailure = AtomicReference<Throwable>()

        /** The outermost boundary of the run (ADR 0007, row 3): reads every Source, then ends the run by the recorded [Stop]. */
        suspend fun run() {
            try {
                read()
                end()
            } catch (lost: LeaseLost) {
                // ADR 0002, amendment "lost Run lease": the run appends nothing more and finishes nothing.
            } catch (thrown: Throwable) {
                // When the Executor shuts down after a port threw, the exception of the port stays the reason of the failure.
                val failure = sourceFailure.get()?.takeUnless { it is CancellationException } ?: thrown
                // ADR 0007, amendment of 2026-12-09: when the coroutine of the run is cancelled, the run finishes nothing, and the next
                // begin of the Project marks the run Interrupted once its Run lease expires. A CancellationException that a port throws
                // while the coroutine is active is a failure of row 3.
                if (failure is CancellationException && !currentCoroutineContext().isActive) throw failure
                // ADR 0002, amendment "lost Run lease": the run finishes nothing, also when a port threw as well.
                if (synchronized(lock) { stop } == Stop.LeaseLost) throw failure
                // ADR 0007, row 3: the run finishes as Failed and throws the exception again. When the finish fails as well, the run
                // throws the first exception, and the next begin of the Project marks the run Interrupted once its Run lease expires.
                try {
                    finish(RunEnd.FAILED, failure.toString())
                } catch (finishFailure: Throwable) {
                    failure.addSuppressed(finishFailure)
                }
                throw failure
            }
        }

        /**
         * Ends the run by the [Stop] that the run recorded first, or as Completed when nothing stopped the run. The run gets here only
         * when no port threw: an exception of a port ends the run in [run], also after a [Stop] (`indexing.md`, section "Cancellation").
         */
        private fun end() {
            when (val recorded = synchronized(lock) { stop }) {
                null -> {
                    finish(RunEnd.COMPLETED, null)
                }

                is Stop.Failed -> {
                    // ADR 0007, row 2: a Call outcome is an expected outcome, so the run finishes as Failed and throws nothing.
                    finish(RunEnd.FAILED, recorded.reason)
                }

                Stop.Cancellation -> {
                    // `indexing.md`, section "Cancellation", steps 3 and 4: one last update, then the finish.
                    updateSnapshot {
                        order
                            .filter { it.sources.isNotEmpty() && states[it.kind] != KindState.DONE }
                            .forEach { states[it.kind] = KindState.CANCELLED }
                    }
                    finish(RunEnd.CANCELLED, null)
                }

                Stop.LeaseLost -> {
                    // ADR 0002, amendment "lost Run lease": the run finishes nothing.
                    Unit
                }
            }
        }

        /** Starts one coroutine for each Source, in the start order, and waits until every Source is read or stopped. */
        private suspend fun read() {
            updateSnapshot {
                order.filter { it.sources.isEmpty() }.forEach {
                    warnings += "Project ${project.id.value} holds no Source of the Source kind ${it.kind.name}"
                }
            }
            // Records what ended each Source, also a start that the Executor rejected; only [run] catches it (ADR 0007, row 3).
            supervisorScope {
                order.flatMap { it.sources }.forEach { source ->
                    async { readUntilStopped(source) }.invokeOnCompletion { it?.let(::recordFailure) }
                }
            }
            // Cancels the run here when the Executor is shut down, so that it finishes nothing (ADR 0007, amendment of 2026-12-09).
            yield()
            sourceFailure.get()?.let { throw it }
        }

        /** Records the exception that ended the coroutine of a Source: the first one ends the run, and each later one is suppressed. */
        private fun recordFailure(ended: Throwable) {
            if (sourceFailure.compareAndSet(null, ended)) return
            val first = sourceFailure.get()
            if (first !== ended) first.addSuppressed(ended)
        }

        /**
         * Reads one Source to its end, or until the run stops. A [RunStopped] ends here, because [stop] or [sourceFailure] holds the
         * reason, so it hides no exception that a port throws while the Sources stop (ADR 0007, row 3). `use` attaches an exception of
         * the close of a sequence to the [RunStopped]; that exception is an exception of a port too, so the Source throws it.
         */
        private suspend fun readUntilStopped(source: Source) {
            try {
                read(source)
            } catch (stopped: RunStopped) {
                stopped.suppressed.firstOrNull()?.let { throw it }
            }
        }

        /** Reads one Source to its end. A Source kind is reading from the start of its first Source to the end of its last Source. */
        private suspend fun read(source: Source) {
            checkNotStopping()
            val counts = SourceCounts(source)
            updateSnapshot {
                this.counts[source.id] = counts
                states[source.kind] = KindState.READING
            }
            checkNotStopping()
            when (source.kind) {
                SourceKind.VCS -> walk(counts)
                SourceKind.ITS -> readItems(counts, itsSource.read(source, runId, null, window)) { ItsCheckpoint(source.id, it) }
                SourceKind.CI -> readItems(counts, ciSource.read(source, runId, null, window)) { CiCheckpoint(source.id, it) }
            }
            updateSnapshot {
                counts.markReadToEnd()
                warnings += counts.summary(window).warnings
                val left = sourcesNotRead.getValue(source.kind) - 1
                sourcesNotRead[source.kind] = left
                if (left == 0) states[source.kind] = KindState.DONE
            }
        }

        /** Walks each Ref; the Checkpoint of a Ref advances only after the whole Walk of the Ref is stored (`indexing.md`, invariant 6). */
        private suspend fun walk(counts: SourceCounts) {
            val source = counts.source
            for (head in vcsSource.refs(source).valueOf(source)) {
                checkNotStopping()
                vcsSource.walk(source, runId, head, null, window).use { batches ->
                    for (result in batches) {
                        val batch = result.valueOf(source)
                        val items = countItems(SourceKind.VCS, batch.facts, batch.commitStubs)
                        store(counts, FactBatch(project.id, batch.facts, batch.commitStubs, batch.blobs), items, null)
                    }
                }
                checkNotStopping()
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
            checkNotStopping()
            factLog.append(batch, runId)
            updateSnapshot {
                counts.add(items, batch.facts)
                itemsRead.merge(counts.source.kind, items, Long::plus)
                providerTotal?.let { providerTotals[counts.source.id] = it }
            }
            // The boundary between two batches (ADR 0009, decision 5): a Source waits here for its turn when the Executor has fewer
            // threads than the run has Sources, and a Source stops here when the run stops.
            yield()
            checkNotStopping()
        }

        /**
         * Stops the Source when the run stops, so that a stopped run calls no port for the Source and appends nothing more. The
         * exception of another Source sets [sourceFailure]; a Call outcome, a Cancellation and a lost Run lease set [stop] under the
         * lock, in the update of the run snapshot that records them.
         */
        private suspend fun checkNotStopping() {
            currentCoroutineContext().ensureActive()
            if (sourceFailure.get() != null) throw RunStopped()
            synchronized(lock) {
                if (stop != null) throw RunStopped()
            }
        }

        // Until `core` reacts to a Call outcome as `indexing.md`, section "Reaction to a Call outcome", states, every Call outcome ends
        // the run as Failed, in the three steps of that section: a warning in the run snapshot at once, then each other Source stops
        // at its next boundary between two batches, then `run` finishes the run as Failed.
        private fun <T> CallResult<T>.valueOf(source: Source): T =
            when (this) {
                is CallResult.Success -> {
                    value
                }

                is CallResult.Failure -> {
                    val reason = "Source ${source.id.value} answered with the Call outcome $outcome, which ends the Indexing Run"
                    synchronized(lock) {
                        // Each Call outcome records a warning, except after a Cancellation or a lost Run lease (`indexing.md`).
                        if (stop == null || stop is Stop.Failed) {
                            updateSnapshot {
                                warnings += reason
                                if (stop == null) stop = Stop.Failed(reason)
                            }
                        }
                    }
                    throw RunStopped()
                }
            }

        // Changes the fields under the lock, renews the Run lease once 30 s have passed since the last renewal, and sends the run
        // snapshot under the same lock. The first answer that a Cancellation is recorded stops the run, unless a Call outcome stopped
        // the run before (`indexing.md`, section "Cancellation"): the caller reaches [checkNotStopping] before its next call of a port
        // for the Source. An answer that the Run lease is lost stops the run in every case, and throws.
        private fun updateSnapshot(change: () -> Unit) {
            synchronized(lock) {
                if (stop == Stop.LeaseLost) throw LeaseLost()
                change()
                val now = now()
                if (Duration.between(lease.renewedAt, now) >= RENEWAL) lease = leaseRenewedAt(now)
                when (registry.updateSnapshot(snapshot(), lease)) {
                    RunControl.CONTINUE -> {
                        Unit
                    }

                    RunControl.CANCELLATION_REQUESTED -> {
                        if (stop == null) stop = Stop.Cancellation
                    }

                    RunControl.LEASE_LOST -> {
                        stop = Stop.LeaseLost
                        throw LeaseLost()
                    }
                }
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

        /** Saves the Run summary: each Source that the run started, in the start order, and the Source kinds that the run did not read. */
        private fun finish(
            end: RunEnd,
            failureReason: String?,
        ) {
            val summary =
                synchronized(lock) {
                    val sources = order.flatMap { it.sources }.mapNotNull { counts[it.id]?.summary(window) }
                    val kindsNotRead = states.filterValues { it != KindState.DONE }.keys.toSet()
                    RunSummary(runId, end, sources, kindsNotRead, failureReason)
                }
            registry.finishIndexingRun(summary)
        }
    }

    /** What the run has read of one Source so far: the items it examined and the Facts it stored, by the kind of entity. */
    private class SourceCounts(
        val source: Source,
    ) {
        private var items = 0L
        private val factsByKind = mutableMapOf<EntityKind, Long>()
        private var readToEnd = false

        /** Records that the run has read the Source to its end. */
        fun markReadToEnd() {
            readToEnd = true
        }

        fun add(
            items: Long,
            facts: List<Fact>,
        ) {
            this.items += items
            facts.forEach { factsByKind.merge(it.entity.kind, 1L, Long::plus) }
        }

        fun summary(window: IndexWindow): SourceSummary =
            SourceSummary.afterReading(source.id, window.takeIf { readToEnd }, items, factsByKind.toMap())
    }

    /** Why an Indexing Run stops before every Source is read. */
    private sealed interface Stop {
        /** A Call outcome ends the run as Failed (ADR 0007, row 2); [reason] names the Source and the Call outcome. */
        data class Failed(
            val reason: String,
        ) : Stop

        /** A recorded Cancellation ends the run as Cancelled (`indexing.md`, section "Cancellation"). */
        data object Cancellation : Stop

        /** The Run lease is lost, so the run appends nothing more and finishes nothing (ADR 0002, amendment "lost Run lease"). */
        data object LeaseLost : Stop
    }

    /** Ends the read of one Source when the run stops. */
    private open class RunStopped(
        message: String = "the Indexing Run stops",
    ) : RuntimeException(message)

    /** The answer to an update of the run snapshot said that the Run lease is lost. */
    private class LeaseLost : RunStopped("the Run lease is lost")

    private companion object {
        /** The Run lease ends 2 min after its renewal (`CONTEXT.md`, Run lease). */
        val LEASE: Duration = Duration.ofMinutes(2)

        /** The run renews its Run lease once 30 s have passed since the last renewal (`CONTEXT.md`, Run lease). */
        val RENEWAL: Duration = Duration.ofSeconds(30)
    }
}
