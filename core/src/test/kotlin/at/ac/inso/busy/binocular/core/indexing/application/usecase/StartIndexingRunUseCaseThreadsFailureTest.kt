package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeCiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeFactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeVcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.project.application.port.outbound.FakeProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.aProject
import at.ac.inso.busy.binocular.core.project.domain.aSource
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import kotlinx.coroutines.CancellationException
import org.junit.jupiter.api.Timeout
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Proves how the class `StartIndexingRunUseCase` ends an Indexing Run that an exception of a port stops on an Executor of real
 * threads (`core/README.md`, rule 9): ADR 0007, row 3, and the amendments of 2026-11-30 and 2026-12-09; `indexing.md`, section
 * "Cancellation", the decision of 2026-12-15 on an exception of a port after a Cancellation or a Call outcome. Each exception that
 * `core` throws reaches the uncaught-exception handler of the thread, which [TestThreads] records.
 */
class StartIndexingRunUseCaseThreadsFailureTest {
    private val projectId = ProjectId("P")
    private val runId = IndexingRunId("R7")

    // The start order of the four Sources is backend-git, app-issues, web-issues and pipelines.
    private val backendGit = aSource("backend-git", SourceKind.VCS)
    private val appIssues = aSource("app-issues", SourceKind.ITS)
    private val webIssues = aSource("web-issues", SourceKind.ITS)
    private val pipelines = aSource("pipelines", SourceKind.CI)
    private val four = listOf(backendGit, appIssues, webIssues, pipelines)

    private val clock = MutableClock(Instant.parse("2026-12-04T10:00:00Z"))
    private val calls = concurrentList<String>()
    private val registry = FakeRunRegistry(calls, clock)
    private val factLog = FakeFactLog(calls)
    private val vcs = FakeVcsSource(calls)
    private val its = FakeItsSource(calls)
    private val ci = FakeCiSource(calls)
    private val providers = TestProviders(vcs, its, ci)

    // Records a Cancellation, as a second process does.
    private val cancel = CancelIndexingRunUseCase(registry, clock)

    @Test
    @Timeout(60)
    fun `on 4 threads, an exception of one Source ends the Indexing Run as Failed with the exception as the reason`() {
        val threads = TestThreads(4)
        givenPipelinesThrowsAtTheAppendOfItsBatch3(threads)

        threads.runToEnd(aProject(four))

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, an exception of one Source stops each other Source before the next append of that Source`() {
        // Each Source stored 2 batches when the append of batch 3 of pipelines threw.
        val threads = TestThreads(4)
        givenPipelinesThrowsAtTheAppendOfItsBatch3(threads)

        threads.runToEnd(aProject(four))

        assertEquals(four.associate { it.id to 2 }, factLog.appendCounts())
        assertTrue(providers.allClosed(), "core did not close the sequence of every Source")
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, an exception of one Source reaches the uncaught-exception handler`() {
        val threads = TestThreads(4)
        givenPipelinesThrowsAtTheAppendOfItsBatch3(threads)

        val uncaught = threads.runToEnd(aProject(four))

        assertEquals(listOf("disk full"), uncaught.map { it.message })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, an exception of a port after a Cancellation ends the Indexing Run as Failed with the exception as the reason`() {
        runWhereAnAppendOfWebIssuesThrowsAfter(::cancelAtTheUpdateAfterBatch2OfBackendGit)

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, core throws an exception of a port after a Cancellation again`() {
        val uncaught = runWhereAnAppendOfWebIssuesThrowsAfter(::cancelAtTheUpdateAfterBatch2OfBackendGit)

        assertEquals(listOf("disk full"), uncaught.map { it.message })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, when an exception of a port follows a Cancellation, the last update shows no Source kind as cancelled`() {
        runWhereAnAppendOfWebIssuesThrowsAfter(::cancelAtTheUpdateAfterBatch2OfBackendGit)

        assertEquals(
            emptyList(),
            registry.snapshots
                .last()
                .kinds
                .filter { it.state == KindState.CANCELLED }
        )
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, an exception of a port after a Call outcome ends the Indexing Run as Failed with the exception as the reason`() {
        runWhereAnAppendOfWebIssuesThrowsAfter(::answerUnauthorizedAtBatch2OfBackendGit)

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, core throws an exception of a port after a Call outcome again`() {
        val uncaught = runWhereAnAppendOfWebIssuesThrowsAfter(::answerUnauthorizedAtBatch2OfBackendGit)

        assertEquals(listOf("disk full"), uncaught.map { it.message })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, the warning of a Call outcome stays in the run snapshot when an exception of a port follows`() {
        runWhereAnAppendOfWebIssuesThrowsAfter(::answerUnauthorizedAtBatch2OfBackendGit)

        val warning = "Source backend-git answered with the Call outcome Unauthorized, which ends the Indexing Run"
        assertTrue(warning in registry.snapshots.last().warnings, "${registry.snapshots.last().warnings}")
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, when the Run lease is lost and the close of another Source throws, the Indexing Run finishes nothing`() {
        val threads = TestThreads(2)
        givenTheRunLeaseIsLostAndTheCloseOfWebIssuesThrows(threads)

        threads.runToEnd(aProject(listOf(backendGit, webIssues)))

        assertTrue("finish" !in calls)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, when the Run lease is lost and the close of another Source throws, core throws the exception of the close`() {
        val threads = TestThreads(2)
        givenTheRunLeaseIsLostAndTheCloseOfWebIssuesThrows(threads)

        val uncaught = threads.runToEnd(aProject(listOf(backendGit, webIssues)))

        assertEquals(listOf("connection reset"), uncaught.map { it.message })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, when the Run lease is lost after an exception of a port, the Indexing Run finishes nothing`() {
        // The update after the append of backend-git answers LEASE_LOST, after web-issues has ended with the exception.
        runWhereTwoAppendsThrow(IllegalStateException("disk full")) { registry.interrupted = true }

        assertTrue("finish" !in calls)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, when the Run lease is lost after an exception of a port, core throws the exception of the port`() {
        val uncaught = runWhereTwoAppendsThrow(IllegalStateException("disk full")) { registry.interrupted = true }

        assertEquals(listOf("disk full"), uncaught.map { it.message })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, the first of two exceptions of ports is the reason of the failure`() {
        runWhereTwoAppendsThrow(IllegalStateException("disk full")) { throw IllegalStateException("connection reset") }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, core throws the first of two exceptions of ports`() {
        val first = IllegalStateException("disk full")

        val uncaught = runWhereTwoAppendsThrow(first) { throw IllegalStateException("connection reset") }

        assertEquals(listOf<Throwable>(first), uncaught)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, core attaches the second of two exceptions of ports to the first one as suppressed`() {
        val first = IllegalStateException("disk full")
        val second = IllegalStateException("connection reset")

        runWhereTwoAppendsThrow(first) { throw second }

        // kotlinx-coroutines may attach a DiagnosticCoroutineContextException of its own as suppressed as well.
        assertTrue(second in first.suppressed, first.stackTraceToString())
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, a CancellationException of a port stays the reason of the failure when another port throws after it`() {
        // kotlinx-coroutines hands a CancellationException to no uncaught-exception handler, so only the Run summary shows it.
        runWhereTwoAppendsThrow(CancellationException("the store closed")) { throw IllegalStateException("connection reset") }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.util.concurrent.CancellationException: the store closed", summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, core attaches a later exception of a port to a CancellationException of a port as suppressed`() {
        val first = CancellationException("the store closed")
        val second = IllegalStateException("connection reset")

        runWhereTwoAppendsThrow(first) { throw second }

        // kotlinx-coroutines may attach a DiagnosticCoroutineContextException of its own as suppressed as well.
        assertTrue(second in first.suppressed, first.stackTraceToString())
    }

    /** Starts an Indexing Run of every Source kind of the Project on the Executor; the begin must start Indexing Run R7. */
    private fun start(
        executor: Executor,
        project: Project,
    ) {
        val useCase = StartIndexingRunUseCase(FakeProjectCatalog(project), registry, factLog, vcs, its, ci, clock, executor)
        val start = useCase.start(projectId, SelectedSourceKinds(SourceKind.entries.toSet()), RunMode.FULL, null, null)
        check(start == RunStart.Started(runId, IndexWindow.AllHistory)) { "the begin answered $start" }
    }

    /**
     * Runs an Indexing Run of the Project on the threads until no task is left, and closes the threads. Returns the uncaught
     * exceptions.
     */
    private fun TestThreads.runToEnd(project: Project): List<Throwable> =
        use {
            start(it, project)
            it.awaitIdle()
            it.uncaught.toList()
        }

    /** Records a Cancellation of R7; the Cancellation must reach the active Indexing Run. */
    private fun cancelRun() {
        check(cancel.cancel(runId) == CancelResult.Cancelling) { "the Cancellation did not reach Indexing Run R7" }
    }

    /**
     * Each of the 4 Sources holds 10000 batches. Each other Source stores 2 batches and then waits in the read of its batch 3. The
     * append of batch 3 of pipelines then throws. The exception cancels the coroutine of each other Source before the task that
     * threw ends, and each other Source goes on only after that task has ended.
     */
    private fun givenPipelinesThrowsAtTheAppendOfItsBatch3(threads: TestThreads) {
        val others = listOf(backendGit, appIssues, webIssues)
        val waiting = CountDownLatch(others.size)
        val failedTask = AtomicReference<Long>()
        providers.giveEach(others, 10_000, atBatch = 3) {
            waiting.countDown()
            awaitUntil { failedTask.get() != null }
            threads.awaitEnd(failedTask.get())
            null
        }
        providers.give(pipelines, 10_000, atBatch = 3) {
            check(waiting.await(10, TimeUnit.SECONDS)) { "the other Sources did not reach their batch 3 within 10 s" }
            null
        }
        factLog.beforeAppend(3, pipelines.id) {
            failedTask.set(threads.currentTask())
            throw IllegalStateException("disk full")
        }
    }

    /**
     * Runs backend-git and web-issues on 2 threads. web-issues waits in the append of its batch 2 until the function `stopRun`, which
     * runs on the thread of backend-git, has stopped the Indexing Run and the task that stopped it has ended. The append then throws
     * "disk full". `stopRun` receives the latch that opens once web-issues is in that append, and the function to call once it has
     * stopped the Indexing Run. Returns the exceptions that reached the uncaught-exception handler.
     */
    private fun runWhereAnAppendOfWebIssuesThrowsAfter(stopRun: (inAppend: CountDownLatch, stopped: () -> Unit) -> Unit): List<Throwable> {
        val threads = TestThreads(2)
        val inAppend = CountDownLatch(1)
        val stoppingTask = AtomicReference<Long>()
        providers.give(webIssues, 10)
        stopRun(inAppend) { stoppingTask.set(threads.currentTask()) }
        factLog.beforeAppend(2, webIssues.id) {
            inAppend.countDown()
            awaitUntil { stoppingTask.get() != null }
            threads.awaitEnd(stoppingTask.get())
            throw IllegalStateException("disk full")
        }
        return threads.runToEnd(aProject(listOf(backendGit, webIssues)))
    }

    /**
     * backend-git reads its batch 2 once web-issues is in its append, and the update after batch 2 of backend-git records a
     * Cancellation.
     */
    private fun cancelAtTheUpdateAfterBatch2OfBackendGit(
        inAppend: CountDownLatch,
        stopped: () -> Unit,
    ) {
        providers.give(backendGit, 10, atBatch = 2) {
            check(inAppend.await(10, TimeUnit.SECONDS)) { "web-issues did not reach its batch 2 within 10 s" }
            null
        }
        registry.atUpdate({ factLog.appends(backendGit.id) == 2 }) {
            cancelRun()
            stopped()
        }
    }

    /** backend-git answers Unauthorized at its batch 2, once web-issues is in its append. */
    private fun answerUnauthorizedAtBatch2OfBackendGit(
        inAppend: CountDownLatch,
        stopped: () -> Unit,
    ) {
        providers.give(backendGit, 10, atBatch = 2) {
            check(inAppend.await(10, TimeUnit.SECONDS)) { "web-issues did not reach its batch 2 within 10 s" }
            stopped()
            CallOutcome.Unauthorized
        }
    }

    /**
     * backend-git and web-issues hold 5 batches each. web-issues waits in the read of its batch 2 until backend-git closes its Walk.
     * The first append of backend-git waits until web-issues is in that read, and a later begin then takes the Project, so the update
     * after the append answers LEASE_LOST. The close of the sequence of web-issues throws before backend-git closes its Walk.
     */
    private fun givenTheRunLeaseIsLostAndTheCloseOfWebIssuesThrows(threads: TestThreads) {
        val inCall = CountDownLatch(1)
        val closing = CountDownLatch(1)
        val failedTask = AtomicReference<Long>()
        providers.give(backendGit, 5)
        providers.give(webIssues, 5, atBatch = 2) {
            inCall.countDown()
            check(closing.await(10, TimeUnit.SECONDS)) { "backend-git did not stop within 10 s" }
            null
        }
        factLog.beforeAppend(1, backendGit.id) {
            check(inCall.await(10, TimeUnit.SECONDS)) { "web-issues did not reach its batch 2 within 10 s" }
            registry.interrupted = true
        }
        providers.sequences.getValue(webIssues.id).onClose = {
            failedTask.set(threads.currentTask())
            throw IllegalStateException("connection reset")
        }
        providers.sequences.getValue(backendGit.id).onClose = {
            closing.countDown()
            awaitUntil { failedTask.get() != null }
            threads.awaitEnd(failedTask.get())
        }
    }

    /**
     * Runs backend-git and web-issues on 2 threads. The first append of web-issues throws the exception `first`. backend-git is in its
     * own first append at that moment, goes on only after the task that threw has ended, and then runs the function `second`.
     * Returns the exceptions that reached the uncaught-exception handler.
     */
    private fun runWhereTwoAppendsThrow(
        first: Throwable,
        second: () -> Unit,
    ): List<Throwable> {
        val threads = TestThreads(2)
        val inAppend = CountDownLatch(1)
        val failedTask = AtomicReference<Long>()
        providers.give(backendGit, 5)
        providers.give(webIssues, 5)
        factLog.beforeAppend(1, webIssues.id) {
            check(inAppend.await(10, TimeUnit.SECONDS)) { "backend-git did not reach its append within 10 s" }
            failedTask.set(threads.currentTask())
            throw first
        }
        factLog.beforeAppend(1, backendGit.id) {
            inAppend.countDown()
            awaitUntil { failedTask.get() != null }
            threads.awaitEnd(failedTask.get())
            second()
        }
        return threads.runToEnd(aProject(listOf(backendGit, webIssues)))
    }
}
