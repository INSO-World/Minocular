package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildId
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildStart
import at.ac.inso.busy.binocular.core.indexing.domain.ResetCode
import at.ac.inso.busy.binocular.core.indexing.domain.RunBegin
import at.ac.inso.busy.binocular.core.indexing.domain.RunControl
import at.ac.inso.busy.binocular.core.indexing.domain.RunLease
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Clock
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private const val NOT_USED = "an Indexing Run does not call this operation while it reads"

/**
 * A RunRegistry of one Project that holds the Run lease of the active Indexing Run. A later begin of another Indexing Run marks
 * the run Interrupted only when the Run lease has expired ([laterBegin]); from then on, each update of the run snapshot answers
 * LEASE_LOST and each finish throws (`ports.md`, row `RunRegistry`; ADR 0002, amendment "lost Run lease"). A Cancellation of the
 * active Indexing Run, while its Run lease holds, answers Cancelling; from then on, each update of the run snapshot answers
 * CANCELLATION_REQUESTED (ADR 0002, amendment "Blob content and Cancellation"). Each call is written into the shared list of
 * calls, as "begin", "snapshot", "finish" or "cancel", so that a test can check the order of the calls across the ports. The fake
 * accepts calls from several threads in parallel (`ports.md`, section "Decisions this view fixes").
 */
class FakeRunRegistry(
    private val calls: MutableList<String>,
    private val clock: Clock,
) : RunRegistry {
    /** The arguments of one begin of an Indexing Run, which the registry stores with the active Indexing Run. */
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
        private set

    /** The point in time of the Cancellation that the registry recorded for the active Indexing Run, or null. */
    @Volatile
    var cancellationRequestedAt: Instant? = null
        private set

    /** True once a Cancellation of the active Indexing Run is recorded. */
    val cancellationRecorded: Boolean get() = cancellationRequestedAt != null

    val begins = concurrentList<Begin>()
    val snapshots = concurrentList<RunSnapshot>()
    val leases = concurrentList<RunLease>()
    val summaries = concurrentList<RunSummary>()

    /** The largest number of updates of the run snapshot that ran at the same time. */
    val maxParallelUpdates = AtomicInteger()
    private val parallelUpdates = AtomicInteger()

    private val updateHooks = CopyOnWriteArrayList<UpdateHook>()

    @Volatile
    private var lease: RunLease? = null

    // A later begin and the part of an update that checks for Interrupted and stores the Run lease run one at a time.
    private val leaseLock = Any()

    /** The id of the active Indexing Run: set by a begin that answers Started, and cleared by its finish. */
    @Volatile
    private var active: IndexingRunId? = null

    /**
     * A later begin of another Indexing Run of the Project. The begin first runs the step `first`, which may move the Clock, and then
     * marks the run Interrupted when the Run lease has expired at the current time of the Clock. No update of the run snapshot stores a
     * Run lease between the step and the check. Returns whether the run is Interrupted.
     */
    fun laterBegin(first: () -> Unit = {}): Boolean =
        synchronized(leaseLock) {
            first()
            if (!checkNotNull(lease).until.isAfter(clock.instant())) interrupted = true
            interrupted
        }

    /**
     * Runs the action once, on the thread of the update, at the start of the first update of the run snapshot that the condition
     * accepts. The action may wait, record a Cancellation, mark the run Interrupted or throw.
     */
    fun atUpdate(
        condition: (RunSnapshot) -> Boolean,
        action: () -> Unit,
    ) {
        updateHooks += UpdateHook(condition, action)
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
            updateHooks.filter { it.condition(snapshot) && it.fired.compareAndSet(false, true) }.forEach { it.action() }
            synchronized(leaseLock) {
                if (interrupted) return RunControl.LEASE_LOST
                snapshots += snapshot
                leases += lease
                this.lease = lease
            }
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

    /** Records the Cancellation only for the active Indexing Run whose Run lease holds at the point in time of the request. */
    override fun requestCancellation(
        runId: IndexingRunId,
        requestedAt: Instant,
    ): CancelResult {
        calls += "cancel"
        val leaseHolds = lease?.until?.isAfter(requestedAt) ?: false
        if (runId != active || interrupted || !leaseHolds) return CancelResult.NotActive
        cancellationRequestedAt = requestedAt
        return CancelResult.Cancelling
    }

    override fun finishRebuild(
        rebuildId: RebuildId,
        end: RebuildEnd,
    ): Unit = error(NOT_USED)

    private class UpdateHook(
        val condition: (RunSnapshot) -> Boolean,
        val action: () -> Unit,
    ) {
        val fired = AtomicBoolean()
    }
}
