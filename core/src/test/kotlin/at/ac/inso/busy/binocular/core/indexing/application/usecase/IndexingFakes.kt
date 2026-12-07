package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.CiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.ItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.RunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.VcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.BatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.Checkpoint
import at.ac.inso.busy.binocular.core.indexing.domain.CiCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.FactBatch
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.ItsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.LatestFactKey
import at.ac.inso.busy.binocular.core.indexing.domain.ProjectionChunk
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildId
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildStart
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.ResetCode
import at.ac.inso.busy.binocular.core.indexing.domain.RunBegin
import at.ac.inso.busy.binocular.core.indexing.domain.RunControl
import at.ac.inso.busy.binocular.core.indexing.domain.RunLease
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.links.domain.Link
import at.ac.inso.busy.binocular.core.links.domain.LinkTarget
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.recording.domain.KeyPage
import at.ac.inso.busy.binocular.core.recording.domain.ListCursor
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import at.ac.inso.busy.binocular.core.vcs.domain.Ref
import java.time.Instant

// Fakes of the outbound ports that an Indexing Run calls while it reads. Each fake writes each call into one shared list of
// calls, such as "append" or "walk backend-git main", so that a test can check the order of the calls across the ports.

private const val NOT_USED = "an Indexing Run does not call this operation while it reads"

/** A sequence of batches that yields the result of one step for each batch, and records whether `core` closed the sequence. */
class FakeBatches<T>(
    private val steps: List<() -> CallResult<T>>,
) : BatchSequence<T> {
    var closed = false
        private set

    override fun iterator(): Iterator<CallResult<T>> = steps.asSequence().map { it() }.iterator()

    override fun close() {
        closed = true
    }
}

/** A sequence of batches that answers each batch with success. */
fun <T> batches(vararg batches: T): FakeBatches<T> = FakeBatches(batches.map { batch -> { CallResult.Success(batch) } })

/** The arguments of one read of a Source port. */
data class Read(
    val sourceId: SourceId,
    val runId: IndexingRunId,
    val checkpoint: Checkpoint?,
    val window: IndexWindow,
)

class FakeRunRegistry(
    private val calls: MutableList<String>,
) : RunRegistry {
    /** The arguments of one begin of an Indexing Run. */
    data class Begin(
        val projectId: ProjectId,
        val kinds: SelectedSourceKinds,
        val mode: RunMode,
        val window: IndexWindow?,
        val resetCode: ResetCode?,
        val lease: RunLease,
    )

    var answer: RunBegin = RunStart.Started(IndexingRunId("R7"))
    val begins = mutableListOf<Begin>()
    val snapshots = mutableListOf<RunSnapshot>()
    val summaries = mutableListOf<RunSummary>()

    override fun beginIndexingRun(
        projectId: ProjectId,
        kinds: SelectedSourceKinds,
        mode: RunMode,
        window: IndexWindow?,
        resetCode: ResetCode?,
        lease: RunLease,
    ): RunBegin {
        calls += "begin"
        begins += Begin(projectId, kinds, mode, window, resetCode, lease)
        return answer
    }

    override fun updateSnapshot(
        snapshot: RunSnapshot,
        lease: RunLease,
    ): RunControl {
        calls += "snapshot"
        snapshots += snapshot
        return RunControl.CONTINUE
    }

    override fun finishIndexingRun(summary: RunSummary) {
        calls += "finish"
        summaries += summary
    }

    override fun beginRebuild(
        projectId: ProjectId,
        lease: RunLease,
    ): RebuildStart = error(NOT_USED)

    override fun requestCancellation(
        runId: IndexingRunId,
        requestedAt: Instant,
    ): CancelResult = error(NOT_USED)

    override fun finishRebuild(
        rebuildId: RebuildId,
        end: RebuildEnd,
    ): Unit = error(NOT_USED)
}

class FakeFactLog(
    private val calls: MutableList<String>,
) : FactLog {
    val appended = mutableListOf<FactBatch>()
    val runIds = mutableListOf<IndexingRunId>()

    override fun append(
        batch: FactBatch,
        runId: IndexingRunId,
    ) {
        calls += "append"
        appended += batch
        runIds += runId
    }

    override fun blobs(
        projectId: ProjectId,
        keys: Set<Blob.Key>,
    ): Map<Blob.Key, Blob> = error(NOT_USED)

    override fun checkpoints(
        projectId: ProjectId,
        sourceId: SourceId,
    ): List<Checkpoint> = error(NOT_USED)

    override fun latestFacts(
        projectId: ProjectId,
        keys: Set<LatestFactKey>,
    ): Map<LatestFactKey, Fact> = error(NOT_USED)

    override fun commitStubs(
        projectId: ProjectId,
        commits: Set<Commit.Key>,
    ): Map<Commit.Key, CommitStub> = error(NOT_USED)

    override fun unresolvedLinks(
        projectId: ProjectId,
        targets: Set<LinkTarget>,
    ): Map<LinkTarget, List<Link>> = error(NOT_USED)

    override fun touchedEntities(
        projectId: ProjectId,
        cursor: ListCursor?,
        pageSize: Int,
    ): KeyPage = error(NOT_USED)

    override fun facts(
        projectId: ProjectId,
        entities: Set<EntityKey>,
    ): Map<EntityKey, List<Fact>> = error(NOT_USED)

    override fun writeChunk(
        chunk: ProjectionChunk,
        work: ActiveWork,
    ): Unit = error(NOT_USED)
}

class FakeVcsSource(
    private val calls: MutableList<String>,
) : VcsSource {
    val refs = mutableMapOf<SourceId, CallResult<List<RefHead>>>()
    val walks = mutableMapOf<Ref.Key, FakeBatches<VcsBatch>>()
    val reads = mutableListOf<Read>()

    override fun refs(source: Source): CallResult<List<RefHead>> {
        calls += "refs ${source.id.value}"
        return refs.getValue(source.id)
    }

    override fun walk(
        source: Source,
        runId: IndexingRunId,
        head: RefHead,
        checkpoint: VcsCheckpoint?,
        window: IndexWindow,
    ): BatchSequence<VcsBatch> {
        calls += "walk ${source.id.value} ${head.ref.name}"
        reads += Read(source.id, runId, checkpoint, window)
        return walks.getValue(head.ref)
    }

    override fun testConnection(source: Source): CallResult<Unit> = error(NOT_USED)
}

class FakeItsSource(
    private val calls: MutableList<String>,
) : ItsSource {
    val sequences = mutableMapOf<SourceId, FakeBatches<ItemBatch>>()
    val reads = mutableListOf<Read>()

    override fun read(
        source: Source,
        runId: IndexingRunId,
        checkpoint: ItsCheckpoint?,
        window: IndexWindow,
    ): BatchSequence<ItemBatch> {
        calls += "read ${source.id.value}"
        reads += Read(source.id, runId, checkpoint, window)
        return sequences.getValue(source.id)
    }

    override fun testConnection(source: Source): CallResult<Unit> = error(NOT_USED)
}

class FakeCiSource(
    private val calls: MutableList<String>,
) : CiSource {
    val sequences = mutableMapOf<SourceId, FakeBatches<ItemBatch>>()
    val reads = mutableListOf<Read>()

    override fun read(
        source: Source,
        runId: IndexingRunId,
        checkpoint: CiCheckpoint?,
        window: IndexWindow,
    ): BatchSequence<ItemBatch> {
        calls += "read ${source.id.value}"
        reads += Read(source.id, runId, checkpoint, window)
        return sequences.getValue(source.id)
    }

    override fun testConnection(source: Source): CallResult<Unit> = error(NOT_USED)
}
