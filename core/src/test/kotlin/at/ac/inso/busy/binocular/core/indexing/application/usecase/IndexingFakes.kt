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
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

// Fakes of the outbound ports that an Indexing Run calls while it reads. Each fake writes each call into one shared list of
// calls, such as "append" or "walk backend-git main", so that a test can check the order of the calls across the ports. Each
// fake accepts calls from several threads in parallel (`ports.md`, section "Decisions this view fixes"), so that a test can run
// the use case on an Executor of real threads.

private const val NOT_USED = "an Indexing Run does not call this operation while it reads"

/** A list that accepts calls from several threads in parallel. */
fun <T> concurrentList(): MutableList<T> = Collections.synchronizedList(mutableListOf())

/** A Clock that only the test moves forward (`core/README.md`, rule 5); each read returns the point in time of the last move. */
class MutableClock(
    start: Instant,
) : Clock() {
    private val now = AtomicReference(start)

    fun advance(duration: Duration) {
        now.updateAndGet { it.plus(duration) }
    }

    override fun instant(): Instant = now.get()

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId?): Clock = this
}

/** A sequence of batches that yields the result of one step for each batch, and records whether `core` closed the sequence. */
class FakeBatches<T>(
    private val steps: Sequence<() -> CallResult<T>>,
) : BatchSequence<T> {
    constructor(steps: List<() -> CallResult<T>>) : this(steps.asSequence())

    @Volatile
    var closed = false
        private set

    /** Runs at each close: it may throw, as an adapter that cannot free its connection does. */
    @Volatile
    var onClose: () -> Unit = {}

    private val taken = AtomicInteger()

    /** The number of steps that `core` took, that is, the number of batches that `core` asked the sequence for. */
    val stepsTaken: Int get() = taken.get()

    override fun iterator(): Iterator<CallResult<T>> =
        steps
            .map {
                taken.incrementAndGet()
                it()
            }.iterator()

    override fun close() {
        closed = true
        onClose()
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

/**
 * A RunRegistry of one Project that holds the Run lease of the active Indexing Run. A later begin of another Indexing Run marks
 * the run Interrupted only when the Run lease has expired ([laterBegin]); from then on, each update of the run snapshot answers
 * LEASE_LOST and each finish throws (`ports.md`, row `RunRegistry`; ADR 0002, amendment "lost Run lease"). A Cancellation of the
 * active Indexing Run, while its Run lease holds, answers Cancelling; from then on, each update of the run snapshot answers
 * CANCELLATION_REQUESTED (ADR 0002, amendment "Blob content and Cancellation").
 */
class FakeRunRegistry(
    private val calls: MutableList<String>,
    private val clock: Clock,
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

    /** The id of the Indexing Run that the next begin starts. */
    var runId = IndexingRunId("R7")

    /** The stored Index window of the Project. A begin of a start without an Index window answers this Index window. */
    var storedWindow: IndexWindow = IndexWindow.AllHistory

    /** An answer of the begin that replaces `Started`, such as `AlreadyActive`. */
    var answer: RunBegin? = null

    /** Runs at the start of each update of the run snapshot, on the thread of the update. */
    @Volatile
    var onUpdate: (RunSnapshot) -> Unit = {}

    /** Thrown by each finish, when set. */
    @Volatile
    var finishFailure: Throwable? = null

    /** True once a later begin marked the run Interrupted. */
    @Volatile
    var interrupted = false

    /** True once a Cancellation of the active Indexing Run is recorded. */
    @Volatile
    var cancellationRecorded = false

    /** The arguments of each request of a Cancellation, also of a request that answers NotActive. */
    val cancellations = concurrentList<Pair<IndexingRunId, Instant>>()

    val begins = concurrentList<Begin>()
    val snapshots = concurrentList<RunSnapshot>()
    val leases = concurrentList<RunLease>()
    val summaries = concurrentList<RunSummary>()

    /** The largest number of updates of the run snapshot that ran at the same time. */
    val maxParallelUpdates = AtomicInteger()
    private val parallelUpdates = AtomicInteger()

    @Volatile
    private var lease: RunLease? = null

    /** The id of the active Indexing Run: set by a begin that answers Started, and cleared by its finish. */
    @Volatile
    private var active: IndexingRunId? = null

    /** A later begin of another Indexing Run of the Project at the current time of the Clock. Returns whether the run is Interrupted. */
    fun laterBegin(): Boolean {
        if (!checkNotNull(lease).until.isAfter(clock.instant())) interrupted = true
        return interrupted
    }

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
        this.lease = lease
        return answer ?: RunStart.Started(runId, window ?: storedWindow).also { active = it.runId }
    }

    override fun updateSnapshot(
        snapshot: RunSnapshot,
        lease: RunLease,
    ): RunControl {
        maxParallelUpdates.accumulateAndGet(parallelUpdates.incrementAndGet(), ::maxOf)
        try {
            calls += "snapshot"
            onUpdate(snapshot)
            if (interrupted) return RunControl.LEASE_LOST
            snapshots += snapshot
            leases += lease
            this.lease = lease
            return if (cancellationRecorded) RunControl.CANCELLATION_REQUESTED else RunControl.CONTINUE
        } finally {
            parallelUpdates.decrementAndGet()
        }
    }

    override fun finishIndexingRun(summary: RunSummary) {
        calls += "finish"
        check(!interrupted) { "Indexing Run ${summary.runId.value} is not active any more" }
        finishFailure?.let { throw it }
        summaries += summary
        active = null
    }

    override fun beginRebuild(
        projectId: ProjectId,
        lease: RunLease,
    ): RebuildStart = error(NOT_USED)

    /** Records the Cancellation only for the active Indexing Run whose Run lease holds at [requestedAt]. */
    override fun requestCancellation(
        runId: IndexingRunId,
        requestedAt: Instant,
    ): CancelResult {
        calls += "cancel"
        cancellations += runId to requestedAt
        val leaseHolds = lease?.until?.isAfter(requestedAt) ?: false
        if (runId != active || interrupted || !leaseHolds) return CancelResult.NotActive
        cancellationRecorded = true
        return CancelResult.Cancelling
    }

    override fun finishRebuild(
        rebuildId: RebuildId,
        end: RebuildEnd,
    ): Unit = error(NOT_USED)
}

/** The Source of a batch: the Source of its first Fact, or else the Source of its Checkpoint. */
fun FactBatch.sourceId(): SourceId? = facts.firstOrNull()?.source?.sourceId ?: checkpoint?.sourceId

/**
 * A FactLog that throws at an append, and stores nothing, when [active] says that the Indexing Run is not the active Indexing Run
 * of its Project any more (ADR 0002, amendment "lost Run lease").
 */
class FakeFactLog(
    private val calls: MutableList<String>,
    private val active: () -> Boolean = { true },
) : FactLog {
    val appended = concurrentList<FactBatch>()
    val runIds = concurrentList<IndexingRunId>()

    /** Runs at the start of each append, on the thread of the append: it may wait, move the Clock or throw. */
    @Volatile
    var onAppend: (FactBatch) -> Unit = {}

    /** The largest number of appends that ran at the same time. */
    val maxParallelAppends = AtomicInteger()
    private val parallelAppends = AtomicInteger()
    private val appendsBySource = ConcurrentHashMap<SourceId, AtomicInteger>()

    /** The number of stored appends of the Source. */
    fun appends(sourceId: SourceId): Int = appendsBySource[sourceId]?.get() ?: 0

    /** The number of stored appends of each Source, at the moment of the call. */
    fun appendCounts(): Map<SourceId, Int> = appendsBySource.mapValues { it.value.get() }

    override fun append(
        batch: FactBatch,
        runId: IndexingRunId,
    ) {
        maxParallelAppends.accumulateAndGet(parallelAppends.incrementAndGet(), ::maxOf)
        try {
            onAppend(batch)
            check(active()) { "Indexing Run ${runId.value} is not the active Indexing Run of its Project any more" }
            calls += "append"
            appended += batch
            runIds += runId
            batch.sourceId()?.let { appendsBySource.computeIfAbsent(it) { AtomicInteger() }.incrementAndGet() }
        } finally {
            parallelAppends.decrementAndGet()
        }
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
    val refs = ConcurrentHashMap<SourceId, CallResult<List<RefHead>>>()
    val walks = ConcurrentHashMap<Ref.Key, FakeBatches<VcsBatch>>()
    val reads = concurrentList<Read>()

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
    val sequences = ConcurrentHashMap<SourceId, FakeBatches<ItemBatch>>()
    val reads = concurrentList<Read>()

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
    val sequences = ConcurrentHashMap<SourceId, FakeBatches<ItemBatch>>()
    val reads = concurrentList<Read>()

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
