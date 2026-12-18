package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeCiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeFactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeVcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.FactBatch
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.aBatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.aRunLease
import at.ac.inso.busy.binocular.core.indexing.domain.aVcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.anItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.assertReadStoppedAfter
import at.ac.inso.busy.binocular.core.project.application.port.outbound.FakeProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.aProject
import at.ac.inso.busy.binocular.core.project.domain.aSource
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Proves how the class `StartIndexingRunUseCase` renews and loses the Run lease: `CONTEXT.md`, entry "Run lease", and ADR 0002,
 * amendment "lost Run lease". The Indexing Run renews its Run lease at an update of the run snapshot once 30 s have passed since the
 * last renewal, each time until 2 min after the renewal. Each test runs the Indexing Run on a `StandardTestDispatcher` and moves the
 * Clock in the steps of the sequences of batches (`core/README.md`, rules 5 and 9).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StartIndexingRunUseCaseRunLeaseTest {
    private val projectId = ProjectId("P")
    private val itsOnly = SelectedSourceKinds(setOf(SourceKind.ITS))

    private val backendGit = aSource("backend-git", SourceKind.VCS)
    private val webIssues = aSource("web-issues", SourceKind.ITS)

    private val main = Branch.Key(backendGit.id, "main")
    private val commitA = Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")
    private val commitB = Commit.Key("9fceb02d0ae598e95dc970b74767f19372d61af8")

    private val startedAt = Instant.parse("2026-12-04T10:00:00Z")
    private val clock = MutableClock(startedAt)
    private val calls = concurrentList<String>()
    private val registry = FakeRunRegistry(calls, clock)
    private val factLog = FakeFactLog(calls) { !registry.interrupted }
    private val vcs = FakeVcsSource(calls)
    private val its = FakeItsSource(calls)
    private val ci = FakeCiSource(calls)
    private val catalog = FakeProjectCatalog(aProject(listOf(webIssues)))

    private val dispatcher = StandardTestDispatcher()
    private val useCase = StartIndexingRunUseCase(catalog, registry, factLog, vcs, its, ci, clock, dispatcher.asExecutor())

    @Test
    fun `an update 30 s after the last renewal renews the Run lease until 2 min after the update`() =
        runTest(dispatcher) {
            its.sequences[webIssues.id] = FakeBatches(listOf(answerAfter(Duration.ofSeconds(30), "#1")))

            startAndRun()

            assertEquals(aRunLease(startedAt.plusSeconds(30), startedAt.plusSeconds(150)), registry.leases.last())
        }

    @Test
    fun `an update 29999 ms after the last renewal keeps the Run lease`() =
        runTest(dispatcher) {
            its.sequences[webIssues.id] = FakeBatches(listOf(answerAfter(Duration.ofMillis(29_999), "#1")))

            startAndRun()

            assertEquals(aRunLease(startedAt, startedAt.plusSeconds(120)), registry.leases.last())
        }

    @Test
    fun `an update 30 s after a renewal renews the Run lease again`() =
        runTest(dispatcher) {
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofSeconds(30), "#1"), answerAfter(Duration.ofSeconds(30), "#2")))

            startAndRun()

            assertEquals(aRunLease(startedAt.plusSeconds(60), startedAt.plusSeconds(180)), registry.leases.last())
        }

    @Test
    fun `an update 29999 ms after a renewal keeps the Run lease of the renewal`() =
        runTest(dispatcher) {
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofSeconds(30), "#1"), answerAfter(Duration.ofMillis(29_999), "#2")))

            startAndRun()

            assertEquals(aRunLease(startedAt.plusSeconds(30), startedAt.plusSeconds(150)), registry.leases.last())
        }

    @Test
    fun `a batch of 90 s after an update without a renewal keeps the Run lease, so no later begin takes the Project`() =
        runTest(dispatcher) {
            // `CONTEXT.md`, Run lease: the update after batch 1, at 29999 ms, does not renew the Run lease that ends at 120 s. Batch 2
            // takes 90 s and ends at 119999 ms, 1 ms before the Run lease ends.
            its.sequences[webIssues.id] =
                FakeBatches(
                    listOf(
                        answerAfter(Duration.ofMillis(29_999), "#1"),
                        answerAfter(Duration.ofSeconds(90), "#2") { registry.laterBegin() },
                    ),
                )

            startAndRun()

            assertFalse(registry.interrupted)
        }

    @Test
    fun `a batch of 90001 ms after an update without a renewal lets the Run lease expire, so a later begin takes the Project`() {
        // Batch 2 ends at 120 s, when the Run lease ends. The store then rejects the append of batch 2, and runTest throws the
        // rejection at its end.
        its.sequences[webIssues.id] =
            FakeBatches(
                listOf(
                    answerAfter(Duration.ofMillis(29_999), "#1"),
                    answerAfter(Duration.ofMillis(90_001), "#2") { registry.laterBegin() },
                ),
            )

        assertFailsWith<IllegalStateException> { runTest(dispatcher) { startAndRun() } }

        assertTrue(registry.interrupted)
    }

    @Test
    fun `a Run lease that expired without a later begin is renewed at the next update`() =
        runTest(dispatcher) {
            // ADR 0002, amendment "lost Run lease": only a later begin takes the Project from an Indexing Run whose Run lease has expired.
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofMinutes(3), "#1"), answerAfter(Duration.ofSeconds(1), "#2")))

            startAndRun()

            assertEquals(aRunLease(startedAt.plusSeconds(180), startedAt.plusSeconds(300)), registry.leases.last())
        }

    @Test
    fun `an Indexing Run whose Run lease expired without a later begin completes`() =
        runTest(dispatcher) {
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofMinutes(3), "#1"), answerAfter(Duration.ofSeconds(1), "#2")))

            startAndRun()

            assertEquals(RunEnd.COMPLETED, registry.summaries.single().end)
        }

    @Test
    fun `when an update answers that the Run lease is lost, the Indexing Run stops the Walk at once`() =
        runTest(dispatcher) {
            val walk = aBatchSequence(aVcsBatch(backendGit, listOf(commitB)), aVcsBatch(backendGit, listOf(commitA)))
            givenTheRunLeaseIsLostAfterBatch1Of(walk)

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS)))

            assertReadStoppedAfter(1, walk)
        }

    @Test
    fun `when an update answers that the Run lease is lost, the Indexing Run appends nothing more`() =
        runTest(dispatcher) {
            val batch1 = aVcsBatch(backendGit, listOf(commitB))
            givenTheRunLeaseIsLostAfterBatch1Of(aBatchSequence(batch1, aVcsBatch(backendGit, listOf(commitA))))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS)))

            assertEquals(listOf(FactBatch(projectId, batch1.facts)), factLog.appended)
        }

    @Test
    fun `when an update answers that the Run lease is lost, the Indexing Run finishes nothing`() =
        runTest(dispatcher) {
            givenTheRunLeaseIsLostAfterBatch1Of(
                aBatchSequence(aVcsBatch(backendGit, listOf(commitB)), aVcsBatch(backendGit, listOf(commitA)))
            )

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS)))

            assertTrue("finish" !in calls)
        }

    @Test
    fun `when a later begin takes the Project while a Source reads a batch, the store rejects the append and core throws the rejection`() {
        // ADR 0002, amendment "lost Run lease", the example: batch 2 of web-issues takes 3 min, so the Run lease of R7 expires, and a
        // later begin marks R7 Interrupted. FactLog throws at the append.
        its.sequences[webIssues.id] =
            FakeBatches(
                listOf(
                    answerAfter(Duration.ofSeconds(1), "#1"),
                    answerAfter(Duration.ofMinutes(3), "#2") { registry.laterBegin() },
                    answerAfter(Duration.ofSeconds(1), "#3"),
                ),
            )

        val error = assertFailsWith<IllegalStateException> { runTest(dispatcher) { startAndRun() } }

        assertEquals("Indexing Run R7 is not the active Indexing Run of its Project any more", error.message)
    }

    /** Starts an Indexing Run of Project P and runs it until no coroutine has a step left (`core/README.md`, rule 9). */
    private fun TestScope.startAndRun(kinds: SelectedSourceKinds = itsOnly): RunStart {
        val start = useCase.start(projectId, kinds, RunMode.FULL, null, null)
        advanceUntilIdle()
        return start
    }

    /** Configures Project P with the Sources, in the order of the arguments. */
    private fun givenProject(vararg sources: Source) {
        catalog.configured = listOf(aProject(sources.toList()))
    }

    /**
     * backend-git walks main over the sequence, and web-issues holds one batch. The Run lease of R7 expires while backend-git stores
     * batch 1, and a later begin marks R7 Interrupted before the update that follows the append; web-issues has not started yet.
     */
    private fun givenTheRunLeaseIsLostAfterBatch1Of(walk: FakeBatches<VcsBatch>) {
        givenProject(backendGit, webIssues)
        vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, commitB)))
        vcs.walks[main] = walk
        its.sequences[webIssues.id] = aBatchSequence(anItemBatch(webIssues))
        registry.atUpdate({ factLog.appended.size == 1 }) {
            clock.advance(Duration.ofMinutes(3))
            registry.laterBegin()
        }
    }

    /** A step of web-issues that answers a batch with the Issue once the Clock has moved by the duration. */
    private fun answerAfter(
        duration: Duration,
        item: String,
        whenAnswered: () -> Unit = {},
    ): () -> CallResult<ItemBatch> =
        {
            clock.advance(duration)
            whenAnswered()
            CallResult.Success(anItemBatch(webIssues, items = listOf(item)))
        }
}
