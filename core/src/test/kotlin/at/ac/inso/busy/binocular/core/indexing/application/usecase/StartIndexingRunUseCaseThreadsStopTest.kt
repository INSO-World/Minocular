package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeCiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeFactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeVcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.aVcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.assertReadStoppedAfter
import at.ac.inso.busy.binocular.core.project.application.port.outbound.FakeProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.aProject
import at.ac.inso.busy.binocular.core.project.domain.aSource
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import org.junit.jupiter.api.Timeout
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Proves how the class `StartIndexingRunUseCase` stops an Indexing Run on an Executor of real threads (`core/README.md`, rule 9):
 * when one Source answers a Call outcome (`indexing.md`, section "Reaction to a Call outcome"), when the Run lease is lost (ADR 0002,
 * amendment "lost Run lease"), and on a Cancellation (`indexing.md`, section "Cancellation"). Each other Source stops before its
 * next append. A Source that had begun an append when the Indexing Run stopped may end that append.
 */
class StartIndexingRunUseCaseThreadsStopTest {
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
    fun `on 4 threads, a Call outcome of one Source stops each other Source before the next append of that Source`() {
        val atWarning = givenWebIssuesAnswersUnauthorizedOnceEachOtherSourceStored3Batches()

        TestThreads(4).runToEnd(aProject(four))

        assertEachSourceStoppedBeforeItsNextAppend(checkNotNull(atWarning.get()), listOf(backendGit, appIssues, pipelines))
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, a Call outcome of one Source ends the Indexing Run as Failed with the warning of the Call outcome as the reason`() {
        givenWebIssuesAnswersUnauthorizedOnceEachOtherSourceStored3Batches()

        TestThreads(4).runToEnd(aProject(four))

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("Source web-issues answered with the Call outcome Unauthorized, which ends the Indexing Run", summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, a lost Run lease stops each Source before the next append of that Source`() {
        // The FakeFactLog of this class accepts each append, so that only `core` stops the appends.
        val atLoss = givenTheRunLeaseIsLostOnceTheSourcesStored12Batches()

        TestThreads(4).runToEnd(aProject(four))

        assertEachSourceStoppedBeforeItsNextAppend(checkNotNull(atLoss.get()), four)
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, an Indexing Run that loses its Run lease finishes nothing`() {
        givenTheRunLeaseIsLostOnceTheSourcesStored12Batches()

        TestThreads(4).runToEnd(aProject(four))

        assertTrue("finish" !in calls)
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, a Cancellation stops each Source before the next append of that Source`() {
        val atCancellation = givenACancellationOnceTheSourcesStored12Batches()

        TestThreads(4).runToEnd(aProject(four))

        assertEachSourceStoppedBeforeItsNextAppend(checkNotNull(atCancellation.get()), four)
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, the Run summary of a cancelled Indexing Run counts each batch that a Source stored`() {
        // A batch that a Source began to append before the Cancellation and stored after the Cancellation counts as well.
        givenACancellationOnceTheSourcesStored12Batches()

        TestThreads(4).runToEnd(aProject(four))

        // Each batch holds 2 items.
        val stored = four.map { it.id to 2L * factLog.appends(it.id) }
        assertEquals(
            stored,
            registry.summaries
                .single()
                .sources
                .map { it.sourceId to it.itemsExamined }
        )
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, the last update of a cancelled Indexing Run shows each Source kind as cancelled`() {
        // No Source reads its 10000 batches to the end, so no Source kind is done.
        givenACancellationOnceTheSourcesStored12Batches()

        TestThreads(4).runToEnd(aProject(four))

        assertEquals(
            setOf(KindState.CANCELLED),
            registry.snapshots
                .last()
                .kinds
                .map { it.state }
                .toSet()
        )
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, a Cancellation during the Walk of a Ref stores no Checkpoint of the Ref`() {
        givenACancellationOnceTheSourcesStored12Batches()

        TestThreads(4).runToEnd(aProject(four))

        assertEquals(emptyList(), factLog.appended.mapNotNull { it.checkpoint as? VcsCheckpoint })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, a Call outcome that a Source receives after the Cancellation records no warning`() {
        givenWebIssuesReceivesUnauthorizedAfterTheCancellation()

        TestThreads(2).runToEnd(aProject(listOf(backendGit, webIssues)))

        assertTrue(registry.snapshots.none { snapshot -> snapshot.warnings.any { "Unauthorized" in it } }, "${registry.snapshots.last()}")
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, a Call outcome that a Source receives after the Cancellation leaves the Indexing Run Cancelled`() {
        givenWebIssuesReceivesUnauthorizedAfterTheCancellation()

        TestThreads(2).runToEnd(aProject(listOf(backendGit, webIssues)))

        val summary = registry.summaries.single()
        assertEquals(RunEnd.CANCELLED, summary.end)
        assertNull(summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, a Call outcome that a Source receives after the Cancellation stops the read of the Source`() {
        givenWebIssuesReceivesUnauthorizedAfterTheCancellation()

        TestThreads(2).runToEnd(aProject(listOf(backendGit, webIssues)))

        assertReadStoppedAfter(2, providers.sequences.getValue(webIssues.id))
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, a Walk that ends after the Run lease is lost appends no Checkpoint of its Ref`() {
        // ADR 0002, amendment "lost Run lease": `core` appends nothing more, also not the Checkpoint of a Ref whose Walk has ended.
        // backend-git stores its only batch of main, and the Walk of main then ends only once an update of web-issues has answered
        // LEASE_LOST.
        val main = Branch.Key(backendGit.id, "main")
        val head = Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")
        val lost = CountDownLatch(1)
        vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, head)))
        vcs.walks[main] =
            FakeBatches(
                sequence<() -> CallResult<VcsBatch>> {
                    yield { CallResult.Success(aVcsBatch(backendGit, listOf(head))) }
                    check(lost.await(10, TimeUnit.SECONDS)) { "the Run lease was not lost within 10 s" }
                },
            )
        // web-issues reads its only batch once the update after the batch of backend-git is stored. The condition reads a copy of
        // the snapshots, because backend-git adds snapshots while web-issues waits.
        providers.give(webIssues, 1) {
            awaitUntil { registry.snapshots.toList().any { it.kind(SourceKind.VCS).itemsRead == 1L } }
            null
        }
        registry.atUpdate({ factLog.appends(webIssues.id) == 1 }) {
            registry.interrupted = true
            lost.countDown()
        }

        TestThreads(2).runToEnd(aProject(listOf(backendGit, webIssues)))

        assertEquals(emptyList(), factLog.appended.mapNotNull { it.checkpoint as? VcsCheckpoint })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, each of two Call outcomes in flight records a warning`() {
        givenTwoCallOutcomesInFlight()

        TestThreads(2).runToEnd(aProject(listOf(appIssues, webIssues)))

        val expected =
            listOf(
                "Source app-issues answered with the Call outcome Unauthorized, which ends the Indexing Run",
                "Source web-issues answered with the Call outcome Unauthorized, which ends the Indexing Run",
            )
        assertEquals(
            expected,
            registry.snapshots
                .last()
                .warnings
                .filter { "Unauthorized" in it }
                .sorted()
        )
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, the warning of the first of two Call outcomes in flight is the reason of the failure`() {
        givenTwoCallOutcomesInFlight()

        TestThreads(2).runToEnd(aProject(listOf(appIssues, webIssues)))

        val first =
            registry.snapshots
                .last()
                .warnings
                .first { "Unauthorized" in it }
        assertEquals(first, registry.summaries.single().failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, a Cancellation during the append of the Checkpoint of a Ref starts no Walk of the next Ref`() {
        givenACancellationDuringTheAppendOfTheCheckpointOfMain()

        TestThreads(2).runToEnd(aProject(listOf(backendGit, webIssues)))

        assertEquals(listOf("walk backend-git main"), calls.toList().filter { it.startsWith("walk") })
    }

    @Test
    @Timeout(60)
    fun `on 2 threads, a Cancellation during the append of the Checkpoint of a Ref keeps the Checkpoint`() {
        // The append of the Checkpoint of main began before the Cancellation.
        givenACancellationDuringTheAppendOfTheCheckpointOfMain()

        TestThreads(2).runToEnd(aProject(listOf(backendGit, webIssues)))

        val main = Branch.Key(backendGit.id, "main")
        assertEquals(listOf(main), factLog.appended.mapNotNull { (it.checkpoint as? VcsCheckpoint)?.ref })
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

    /** Runs an Indexing Run of the Project on the threads until no task is left, and closes the threads. */
    private fun TestThreads.runToEnd(project: Project) {
        use {
            start(it, project)
            it.awaitIdle()
        }
    }

    /** Records a Cancellation of R7; the Cancellation must reach the active Indexing Run. */
    private fun cancelRun() {
        check(cancel.cancel(runId) == CancelResult.Cancelling) { "the Cancellation did not reach Indexing Run R7" }
    }

    /**
     * Each of the 4 Sources holds 10000 batches. web-issues answers Unauthorized at its batch 5, once each other Source has stored 3
     * batches. Returns the number of stored batches of each Source at the update that records the warning of the Call outcome.
     */
    private fun givenWebIssuesAnswersUnauthorizedOnceEachOtherSourceStored3Batches(): AtomicReference<Map<SourceId, Int>> {
        val others = listOf(backendGit, appIssues, pipelines)
        providers.giveEach(others, 10_000)
        providers.give(webIssues, 10, atBatch = 5) {
            awaitUntil { others.all { factLog.appends(it.id) >= 3 } }
            CallOutcome.Unauthorized
        }
        val atWarning = AtomicReference<Map<SourceId, Int>>()
        registry.atUpdate({ snapshot -> snapshot.warnings.any { "Unauthorized" in it } }) { atWarning.set(factLog.appendCounts()) }
        return atWarning
    }

    /**
     * Each of the 4 Sources holds 10000 batches. A later begin takes the Project once the Indexing Run has stored 12 batches and
     * each Source has stored at least 1, so that each Source has opened its sequence of batches; each update from then on answers
     * LEASE_LOST. Returns the number of stored batches of each Source at the loss. On a machine with few cores, 3 Sources can store
     * 12 batches before the thread of the fourth Source runs; that is why the condition waits for each Source.
     */
    private fun givenTheRunLeaseIsLostOnceTheSourcesStored12Batches(): AtomicReference<Map<SourceId, Int>> {
        providers.giveEach(four, 10_000)
        val atLoss = AtomicReference<Map<SourceId, Int>>()
        registry.atUpdate({ factLog.appended.size >= 12 && four.all { factLog.appends(it.id) >= 1 } }) {
            registry.interrupted = true
            atLoss.set(factLog.appendCounts())
        }
        return atLoss
    }

    /**
     * Each of the 4 Sources holds 10000 batches, and reads its batch 2 only once each Source has stored its batch 1, so that no
     * Source reads all its batches before a Source whose thread starts late. A second process records the Cancellation once the
     * Indexing Run has stored 12 batches and each Source has stored at least 1. Returns the number of stored batches of each Source
     * just before the Cancellation.
     */
    private fun givenACancellationOnceTheSourcesStored12Batches(): AtomicReference<Map<SourceId, Int>> {
        providers.giveEach(four, 10_000, atBatch = 2) {
            awaitUntil { four.all { factLog.appends(it.id) >= 1 } }
            null
        }
        val atCancellation = AtomicReference<Map<SourceId, Int>>()
        registry.atUpdate({ factLog.appended.size >= 12 && four.all { factLog.appends(it.id) >= 1 } }) {
            atCancellation.set(factLog.appendCounts())
            cancelRun()
        }
        return atCancellation
    }

    /**
     * web-issues begins the call of its batch 2 and waits in the call. The next update of backend-git after a stored batch of
     * backend-git records the Cancellation, and web-issues then receives Unauthorized. Without a stored batch, the first update of
     * backend-git could record the Cancellation before backend-git opens its Walk. backend-git holds more batches than it can store
     * before web-issues begins its batch 2, also when the thread of web-issues starts late, so an update of backend-git always
     * follows the begin of that call. The Cancellation stops backend-git.
     */
    private fun givenWebIssuesReceivesUnauthorizedAfterTheCancellation() {
        val inCall = CountDownLatch(1)
        val cancelled = CountDownLatch(1)
        providers.give(backendGit, 1_000_000)
        providers.give(webIssues, 10, atBatch = 2) {
            inCall.countDown()
            check(cancelled.await(10, TimeUnit.SECONDS)) { "no Cancellation within 10 s" }
            CallOutcome.Unauthorized
        }
        registry.atUpdate({ inCall.count == 0L && factLog.appends(backendGit.id) >= 1 }) {
            cancelRun()
            cancelled.countDown()
        }
    }

    /**
     * app-issues and web-issues each answer Unauthorized at batch 1, and each waits until both have begun the call, so the first
     * Call outcome cannot stop the call of the other Source.
     */
    private fun givenTwoCallOutcomesInFlight() {
        val inCall = CountDownLatch(2)
        providers.giveEach(listOf(appIssues, webIssues), 3) {
            inCall.countDown()
            check(inCall.await(10, TimeUnit.SECONDS)) { "the 2 Sources did not call at the same time" }
            CallOutcome.Unauthorized
        }
    }

    /**
     * backend-git holds the Refs main and next, and 1 batch on main. It waits in the append of the Checkpoint of main until an update
     * of web-issues has recorded the Cancellation and web-issues has stopped. The update that records the Cancellation runs under the
     * lock of the Indexing Run, and web-issues stops after the update. Without a stored batch, web-issues could stop before it opens
     * its sequence, and the sequence would never close.
     */
    private fun givenACancellationDuringTheAppendOfTheCheckpointOfMain() {
        val main = Branch.Key(backendGit.id, "main")
        val next = Branch.Key(backendGit.id, "next")
        providers.give(backendGit, 1)
        providers.give(webIssues, 1_000_000)
        vcs.refs[backendGit.id] =
            CallResult.Success(
                listOf(
                    RefHead(main, Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")),
                    RefHead(next, Commit.Key("9fceb02d0ae598e95dc970b74767f19372d61af8")),
                ),
            )
        vcs.walks[next] = FakeBatches<VcsBatch>(listOf({ throw IllegalStateException("the Walk of next must not start") }))
        val inCheckpoint = CountDownLatch(1)
        val cancelled = CountDownLatch(1)
        // Append 2 of backend-git is the Checkpoint of main.
        factLog.beforeAppend(2, backendGit.id) {
            inCheckpoint.countDown()
            check(cancelled.await(10, TimeUnit.SECONDS)) { "no Cancellation within 10 s" }
            awaitUntil { providers.sequences.getValue(webIssues.id).closed }
        }
        registry.atUpdate({ inCheckpoint.count == 0L && factLog.appends(webIssues.id) >= 1 }) {
            cancelRun()
            cancelled.countDown()
        }
    }

    /**
     * Checks that each of the Sources stored at most 1 batch more than the count at the stop, and that `core` closed the sequence of
     * batches of each of the Sources.
     */
    private fun assertEachSourceStoppedBeforeItsNextAppend(
        countsAtStop: Map<SourceId, Int>,
        sources: List<Source>,
    ) {
        val stored = sources.associate { it.id to factLog.appends(it.id) }
        assertTrue(sources.all { stored.getValue(it.id) <= countsAtStop.getValue(it.id) + 1 }, "stored $stored, at the stop $countsAtStop")
        assertTrue(sources.all { providers.sequences.getValue(it.id).closed }, "core did not close the sequence of every Source")
    }

    private fun RunSnapshot.kind(kind: SourceKind) = kinds.single { it.kind == kind }
}
