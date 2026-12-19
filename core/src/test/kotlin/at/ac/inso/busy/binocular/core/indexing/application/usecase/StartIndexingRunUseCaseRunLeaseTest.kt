package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.FactBatch
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SourceOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.SourceSummary
import at.ac.inso.busy.binocular.core.indexing.domain.aRunLease
import at.ac.inso.busy.binocular.core.indexing.domain.aVcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.anItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.assertReadStoppedAfter
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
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
class StartIndexingRunUseCaseRunLeaseTest {
    private val startedAt = Instant.parse("2026-12-04T10:00:00Z")

    // The FakeFactLog throws at each append once a later begin has marked R7 Interrupted, as a store does.
    private val fixture = StartIndexingRunUseCaseFixture(clockStart = startedAt, storeRejectsAnInterruptedRun = true)

    @Test
    fun `an update 30 s after the last renewal renews the Run lease until 2 min after the update`() =
        fixture.runTest {
            givenProject(webIssues)
            its.sequences[webIssues.id] = FakeBatches(listOf(answerAfter(Duration.ofSeconds(30), "#1")))

            startAndRun(itsOnly)

            assertEquals(aRunLease(startedAt.plusSeconds(30), startedAt.plusSeconds(150)), registry.leases.last())
        }

    @Test
    fun `an update 29999 ms after the last renewal keeps the Run lease`() =
        fixture.runTest {
            givenProject(webIssues)
            its.sequences[webIssues.id] = FakeBatches(listOf(answerAfter(Duration.ofMillis(29_999), "#1")))

            startAndRun(itsOnly)

            assertEquals(aRunLease(startedAt, startedAt.plusSeconds(120)), registry.leases.last())
        }

    @Test
    fun `an update 30 s after a renewal renews the Run lease again`() =
        fixture.runTest {
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofSeconds(30), "#1"), answerAfter(Duration.ofSeconds(30), "#2")))

            startAndRun(itsOnly)

            assertEquals(aRunLease(startedAt.plusSeconds(60), startedAt.plusSeconds(180)), registry.leases.last())
        }

    @Test
    fun `an update 29999 ms after a renewal keeps the Run lease of the renewal`() =
        fixture.runTest {
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofSeconds(30), "#1"), answerAfter(Duration.ofMillis(29_999), "#2")))

            startAndRun(itsOnly)

            assertEquals(aRunLease(startedAt.plusSeconds(30), startedAt.plusSeconds(150)), registry.leases.last())
        }

    @Test
    fun `a batch of 90 s after an update without a renewal keeps the Run lease, so no later begin takes the Project`() =
        fixture.runTest {
            // `CONTEXT.md`, Run lease: the update after batch 1, at 29999 ms, does not renew the Run lease that ends at 120 s. Batch 2
            // takes 90 s and ends at 119999 ms, 1 ms before the Run lease ends.
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches(
                    listOf(
                        answerAfter(Duration.ofMillis(29_999), "#1"),
                        answerAfter(Duration.ofSeconds(90), "#2") { registry.laterBegin() },
                    ),
                )

            startAndRun(itsOnly)

            assertFalse(registry.interrupted)
        }

    @Test
    fun `a batch of 90001 ms after an update without a renewal lets the Run lease expire, so a later begin takes the Project`() =
        with(fixture) {
            // Batch 2 ends at 120 s, when the Run lease ends. The store then rejects the append of batch 2, and runTest throws the
            // rejection at its end.
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches(
                    listOf(
                        answerAfter(Duration.ofMillis(29_999), "#1"),
                        answerAfter(Duration.ofMillis(90_001), "#2") { registry.laterBegin() },
                    ),
                )

            assertFailsWith<IllegalStateException> { runTest { startAndRun(itsOnly) } }

            assertTrue(registry.interrupted)
        }

    @Test
    fun `a Run lease that expired without a later begin is renewed at the next update`() =
        fixture.runTest {
            // ADR 0002, amendment "lost Run lease": only a later begin takes the Project from an Indexing Run whose Run lease has expired.
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofMinutes(3), "#1"), answerAfter(Duration.ofSeconds(1), "#2")))

            startAndRun(itsOnly)

            assertEquals(aRunLease(startedAt.plusSeconds(180), startedAt.plusSeconds(300)), registry.leases.last())
        }

    @Test
    fun `an Indexing Run whose Run lease expired without a later begin completes`() =
        fixture.runTest {
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches(listOf(answerAfter(Duration.ofMinutes(3), "#1"), answerAfter(Duration.ofSeconds(1), "#2")))

            startAndRun(itsOnly)

            val sources =
                listOf(
                    SourceSummary(
                        webIssues.id,
                        IndexWindow.AllHistory,
                        2,
                        mapOf(EntityKind.ISSUE to 2L),
                        SourceOutcome.CHANGES,
                        emptyList()
                    )
                )
            assertEquals(RunSummary(runId, RunEnd.COMPLETED, sources, emptySet(), null), registry.summaries.single())
        }

    @Test
    fun `when an update answers that the Run lease is lost, the Indexing Run stops the Walk at once`() =
        fixture.runTest {
            val walk = givenMainWalks(listOf(commitB, commitA))
            givenTheRunLeaseIsLostAfterBatch1()

            startAndRun(vcsAndIts)

            assertReadStoppedAfter(1, walk)
        }

    @Test
    fun `when an update answers that the Run lease is lost, the Indexing Run appends nothing more`() =
        fixture.runTest {
            givenMainWalks(listOf(commitB, commitA))
            givenTheRunLeaseIsLostAfterBatch1()

            startAndRun(vcsAndIts)

            assertEquals(listOf(FactBatch(projectId, aVcsBatch(backendGit, listOf(commitB)).facts)), factLog.appended)
        }

    @Test
    fun `when an update answers that the Run lease is lost, the Indexing Run finishes nothing`() =
        fixture.runTest {
            givenMainWalks(listOf(commitB, commitA))
            givenTheRunLeaseIsLostAfterBatch1()

            startAndRun(vcsAndIts)

            assertTrue("finish" !in calls)
        }

    @Test
    fun `when a later begin takes the Project while a Source reads a batch, the store rejects the append and core throws the rejection`() =
        with(fixture) {
            // ADR 0002, amendment "lost Run lease", the example: batch 2 of web-issues takes 3 min, so the Run lease of R7 expires, and a
            // later begin marks R7 Interrupted. FactLog throws at the append.
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches(
                    listOf(
                        answerAfter(Duration.ofSeconds(1), "#1"),
                        answerAfter(Duration.ofMinutes(3), "#2") { registry.laterBegin() },
                        answerAfter(Duration.ofSeconds(1), "#3"),
                    ),
                )

            val error = assertFailsWith<IllegalStateException> { runTest { startAndRun(itsOnly) } }

            assertEquals("Indexing Run R7 is not the active Indexing Run of its Project any more", error.message)
        }

    /**
     * The Project holds backend-git and web-issues, and web-issues holds one batch. The Run lease of R7 expires while backend-git stores
     * its batch 1 of main, and a later begin marks R7 Interrupted before the update that follows the append; web-issues has not started
     * yet. The test gives backend-git the Walk of main.
     */
    private fun StartIndexingRunUseCaseFixture.givenTheRunLeaseIsLostAfterBatch1() {
        givenProject(backendGit, webIssues)
        givenWebIssuesHolds("#1")
        registry.atUpdate({ factLog.appended.size == 1 }) { laterBeginTakesTheProject() }
    }

    /** A step of web-issues that answers a batch with the Issue once the Clock has moved by the duration. */
    private fun StartIndexingRunUseCaseFixture.answerAfter(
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
