package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.FactBatch
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.ItsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.SourceKindProgress
import at.ac.inso.busy.binocular.core.indexing.domain.SourceOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.SourceSummary
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.aBatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.aVcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.anItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.assertReadStoppedAfter
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlinx.coroutines.CancellationException
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Proves how the class `StartIndexingRunUseCase` stops an Indexing Run on a Cancellation: `indexing.md`, section "Cancellation", and
 * ADR 0002, amendment "Blob content and Cancellation". A Cancellation reaches the Indexing Run through the answer of `RunRegistry`
 * to an update of the run snapshot. A Cancellation is no exception (ADR 0007, row 1), so runTest ends without an exception, unless a
 * port throws as well. Each test runs the Indexing Run on a `StandardTestDispatcher` (`core/README.md`, rule 9).
 */
class StartIndexingRunUseCaseCancellationTest {
    private val startedAt = Instant.parse("2026-12-04T10:00:00Z")
    private val fixture = StartIndexingRunUseCaseFixture(clockStart = startedAt)

    @Test
    fun `a Cancellation during batch 1 of 3 of a Walk stops the Walk after batch 1`() =
        fixture.runTest {
            // The Cancellation is recorded while backend-git appends batch 1, so the update after batch 1 answers that a Cancellation
            // is recorded.
            givenProject(backendGit)
            val walk = givenMainWalks(listOf(commitB, commitA, commitC))
            factLog.beforeAppend(1) { cancelRun() }

            startAndRun(vcsOnly)

            assertReadStoppedAfter(1, walk)
        }

    @Test
    fun `a Cancellation during a Walk leaves the Checkpoint of the Ref at its value before the Walk`() =
        fixture.runTest {
            // `indexing.md`, section "Cancellation", and invariant 6.
            givenProject(backendGit)
            givenMainWalks(listOf(commitB, commitA, commitC))
            factLog.beforeAppend(1) { cancelRun() }

            startAndRun(vcsOnly)

            assertEquals(emptyList(), factLog.appended.mapNotNull { it.checkpoint })
        }

    @Test
    fun `a Cancellation ends the Indexing Run as Cancelled with no reason of a failure`() =
        fixture.runTest {
            // `indexing.md`, section "Cancellation", step 4.
            givenProject(backendGit)
            givenMainWalks(listOf(commitB, commitA))
            factLog.beforeAppend(1) { cancelRun() }

            startAndRun(vcsOnly)

            val sources = listOf(SourceSummary(backendGit.id, null, 1, mapOf(EntityKind.COMMIT to 1L), SourceOutcome.CHANGES, emptyList()))
            assertEquals(RunSummary(runId, RunEnd.CANCELLED, sources, setOf(SourceKind.VCS), null), registry.summaries.single())
        }

    @Test
    fun `a Cancellation that an update answers is followed by one last update of the run snapshot and then by the finish`() =
        fixture.runTest {
            // `indexing.md`, section "Cancellation", steps 3 and 4.
            givenProject(backendGit)
            givenMainWalks(listOf(commitB, commitA))
            factLog.beforeAppend(1) { cancelRun() }

            startAndRun(vcsOnly)

            assertEquals(listOf("append", "snapshot", "snapshot", "finish"), calls.takeLast(4))
        }

    @Test
    fun `a Cancellation stops each other Source at its next boundary between two batches`() =
        fixture.runTest {
            // On the single thread of the StandardTestDispatcher, backend-git and web-issues take turns after each batch. The
            // Cancellation is recorded while backend-git appends batch 2; web-issues has stored batch 1 and waits for its turn.
            givenProject(backendGit, webIssues)
            givenMainWalks(listOf(commitB, commitA, commitC))
            val issues = givenWebIssuesHolds("#1", "#2")
            factLog.beforeAppend(2, backendGit.id) { cancelRun() }

            startAndRun(vcsAndIts)

            assertReadStoppedAfter(1, issues)
        }

    @Test
    fun `the batches that an Indexing Run stores before a Cancellation stay stored`() =
        fixture.runTest {
            // `indexing.md`, section "Cancellation": `core` deletes nothing that the Indexing Run stored before the Cancellation.
            givenProject(backendGit, webIssues)
            givenOneRef()
            val main1 = aVcsBatch(backendGit, listOf(commitB))
            val main2 = aVcsBatch(backendGit, listOf(commitA))
            vcs.walks[main] = aBatchSequence(main1, main2, aVcsBatch(backendGit, listOf(commitC)))
            val web1 = anItemBatch(webIssues, items = listOf("#1"), reachedUpTo = Instant.parse("2026-11-20T10:00:00Z"))
            its.sequences[webIssues.id] = aBatchSequence(web1, anItemBatch(webIssues, items = listOf("#2")))
            factLog.beforeAppend(2, backendGit.id) { cancelRun() }

            startAndRun(vcsAndIts)

            val stored =
                listOf(
                    FactBatch(projectId, main1.facts),
                    FactBatch(projectId, web1.facts, checkpoint = ItsCheckpoint(webIssues.id, web1.reachedUpTo)),
                    FactBatch(projectId, main2.facts),
                )
            assertEquals(stored, factLog.appended)
        }

    @Test
    fun `the Run summary of a cancelled Indexing Run counts each batch stored before the Cancellation`() =
        fixture.runTest {
            givenProject(backendGit, webIssues)
            givenMainWalks(listOf(commitB, commitA, commitC))
            givenWebIssuesHolds("#1", "#2")
            factLog.beforeAppend(2, backendGit.id) { cancelRun() }

            startAndRun(vcsAndIts)

            val sources =
                listOf(
                    SourceSummary(backendGit.id, null, 2, mapOf(EntityKind.COMMIT to 2L), SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()),
                )
            assertEquals(
                RunSummary(runId, RunEnd.CANCELLED, sources, setOf(SourceKind.VCS, SourceKind.ITS), null),
                registry.summaries.single()
            )
        }

    @Test
    fun `the last update of a cancelled Indexing Run shows each Source kind with a Source that is not done as cancelled`() =
        fixture.runTest {
            // `indexing.md`, section "Cancellation", step 3. backend-git reads its only batch to the end, and the Cancellation is
            // recorded while web-issues appends batch 2 of 3. The Project holds no CI Source.
            givenProject(backendGit, webIssues)
            givenMainWalks(listOf(commitB))
            givenWebIssuesHolds("#1", "#2", "#3")
            factLog.beforeAppend(2, webIssues.id) { cancelRun() }

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI)))

            val expected =
                listOf(
                    SourceKindProgress(SourceKind.VCS, KindState.DONE, 1, null, startedAt),
                    SourceKindProgress(SourceKind.ITS, KindState.CANCELLED, 2, null, null),
                    SourceKindProgress(SourceKind.CI, KindState.WAITING, 0, null, null),
                )
            assertEquals(expected, registry.snapshots.last().kinds)
        }

    @Test
    fun `the Run summary of a cancelled Indexing Run names the Index window as the range examined only of a Source read to its end`() =
        fixture.runTest {
            givenProject(backendGit, webIssues)
            givenMainWalks(listOf(commitB))
            givenWebIssuesHolds("#1", "#2", "#3")
            factLog.beforeAppend(2, webIssues.id) { cancelRun() }

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI)))

            val sources =
                listOf(
                    SourceSummary(
                        backendGit.id,
                        IndexWindow.AllHistory,
                        1,
                        mapOf(EntityKind.COMMIT to 1L),
                        SourceOutcome.CHANGES,
                        emptyList()
                    ),
                    SourceSummary(webIssues.id, null, 2, mapOf(EntityKind.ISSUE to 2L), SourceOutcome.CHANGES, emptyList()),
                )
            assertEquals(
                RunSummary(runId, RunEnd.CANCELLED, sources, setOf(SourceKind.ITS, SourceKind.CI), null),
                registry.summaries.single()
            )
        }

    @Test
    fun `a Cancellation recorded before the first update of the run snapshot stops the Indexing Run before any Source reads`() =
        fixture.runTest {
            givenACancellationBeforeTheFirstUpdate(SelectedSourceKinds(setOf(SourceKind.ITS, SourceKind.CI)))

            advanceUntilIdle()

            assertEquals(emptyList(), reads())
        }

    @Test
    fun `a Cancellation before any Source reads ends the Indexing Run as Cancelled with no Source in the Run summary`() =
        fixture.runTest {
            givenACancellationBeforeTheFirstUpdate(SelectedSourceKinds(setOf(SourceKind.ITS, SourceKind.CI)))

            advanceUntilIdle()

            val expected = RunSummary(runId, RunEnd.CANCELLED, emptyList(), setOf(SourceKind.ITS, SourceKind.CI), null)
            assertEquals(expected, registry.summaries.single())
        }

    @Test
    fun `a Cancellation before any Source reads shows each selected Source kind as cancelled in the last update`() =
        fixture.runTest {
            givenACancellationBeforeTheFirstUpdate(SelectedSourceKinds(setOf(SourceKind.ITS, SourceKind.CI)))

            advanceUntilIdle()

            val expected =
                listOf(
                    SourceKindProgress(SourceKind.ITS, KindState.CANCELLED, 0, null, null),
                    SourceKindProgress(SourceKind.CI, KindState.CANCELLED, 0, null, null),
                )
            assertEquals(expected, registry.snapshots.last().kinds)
        }

    @Test
    fun `a Cancellation that the update after the last Source answers ends the Indexing Run as Cancelled with each Source kind done`() =
        fixture.runTest {
            // Append 2 of backend-git is the Checkpoint of main after the complete Walk. The Cancellation is recorded during that
            // append, so the update that marks VCS done answers that a Cancellation is recorded.
            givenProject(backendGit)
            givenMainWalks(listOf(commitB))
            factLog.beforeAppend(2) { cancelRun() }

            startAndRun(vcsOnly)

            val sources =
                listOf(
                    SourceSummary(
                        backendGit.id,
                        IndexWindow.AllHistory,
                        1,
                        mapOf(EntityKind.COMMIT to 1L),
                        SourceOutcome.CHANGES,
                        emptyList()
                    )
                )
            assertEquals(RunSummary(runId, RunEnd.CANCELLED, sources, emptySet(), null), registry.summaries.single())
        }

    @Test
    fun `a Cancellation recorded during the append of the Checkpoint of a Ref keeps the Checkpoint`() =
        fixture.runTest {
            // Append 2 of backend-git is the Checkpoint of main after the complete Walk.
            givenProject(backendGit)
            givenMainWalks(listOf(commitB))
            factLog.beforeAppend(2) { cancelRun() }

            startAndRun(vcsOnly)

            assertEquals(VcsCheckpoint(main, commitB), factLog.appended.last().checkpoint)
        }

    @Test
    fun `a Call outcome that the update with the answer of a Cancellation records ends the Indexing Run as Failed`() =
        fixture.runTest {
            // `indexing.md`, section "Cancellation": one update records the warning of the Call outcome and answers that a
            // Cancellation is recorded.
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                FakeBatches<ItemBatch>(
                    listOf(
                        { CallResult.Success(anItemBatch(webIssues, items = listOf("#1"))) },
                        { CallResult.Failure(CallOutcome.Unauthorized) },
                    ),
                )
            val reason = "Source web-issues answered with the Call outcome Unauthorized, which ends the Indexing Run"
            registry.atUpdate({ reason in it.warnings }) { cancelRun() }

            startAndRun(itsOnly)

            // Without the Cancellation, the Call outcome alone ends the Indexing Run as Failed as well.
            assertTrue(registry.cancellationRecorded)
            val sources = listOf(SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()))
            assertEquals(RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.ITS), reason), registry.summaries.single())
        }

    @Test
    fun `when the last update of a cancelled Indexing Run answers that the Run lease is lost, the Indexing Run finishes nothing`() =
        fixture.runTest {
            givenProject(webIssues)
            givenWebIssuesHolds("#1", "#2")
            factLog.beforeAppend(1) { cancelRun() }
            registry.atUpdate({ snapshot -> snapshot.kinds.any { it.state == KindState.CANCELLED } }) { laterBeginTakesTheProject() }

            startAndRun(itsOnly)

            assertTrue("finish" !in calls)
        }

    @Test
    fun `when the last update of a cancelled Indexing Run throws, the Indexing Run ends as Failed with the exception as the reason`() =
        with(fixture) {
            // `indexing.md`, section "Cancellation", the decision of 2026-12-15. runTest throws the exception at its end (ADR 0007, row 3).
            givenProject(webIssues)
            givenWebIssuesHolds("#1", "#2")
            factLog.beforeAppend(1) { cancelRun() }
            registry.atUpdate({ snapshot -> snapshot.kinds.any { it.state == KindState.CANCELLED } }) {
                throw IllegalStateException("connection lost")
            }

            assertFailsWith<IllegalStateException> { runTest { startAndRun(itsOnly) } }

            val sources = listOf(SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()))
            val reason = "java.lang.IllegalStateException: connection lost"
            assertEquals(RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.ITS), reason), registry.summaries.single())
        }

    @Test
    fun `when the close of a sequence throws after a Cancellation, the Indexing Run ends as Failed with the exception as the reason`() =
        with(fixture) {
            // `indexing.md`, section "Cancellation", the decision of 2026-12-15: an exception of a port after a Cancellation decides the
            // end, also an exception of the close of a sequence of batches.
            givenProject(webIssues)
            val issues = givenWebIssuesHolds("#1", "#2")
            issues.onClose = { throw IllegalStateException("connection reset") }
            factLog.beforeAppend(1) { cancelRun() }

            assertFailsWith<IllegalStateException> { runTest { startAndRun(itsOnly) } }

            val sources = listOf(SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()))
            val reason = "java.lang.IllegalStateException: connection reset"
            assertEquals(RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.ITS), reason), registry.summaries.single())
        }

    @Test
    fun `when the close of a sequence throws a CancellationException after a Cancellation, the Indexing Run ends as Failed`() =
        fixture.runTest {
            givenProject(webIssues)
            val issues = givenWebIssuesHolds("#1", "#2")
            issues.onClose = { throw CancellationException("the client closed") }
            factLog.beforeAppend(1) { cancelRun() }

            startAndRun(itsOnly)

            val sources = listOf(SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()))
            val reason = "java.util.concurrent.CancellationException: the client closed"
            assertEquals(RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.ITS), reason), registry.summaries.single())
        }

    @Test
    fun `a Cancellation that the update at the start of a Source answers stops the Indexing Run before the Source reads`() =
        fixture.runTest {
            givenProject(webIssues)
            givenWebIssuesHolds("#1")
            registry.atUpdate({ snapshot -> snapshot.kind(SourceKind.ITS).state == KindState.READING }) { cancelRun() }

            startAndRun(itsOnly)

            assertEquals(emptyList(), reads())
        }

    /**
     * The Project holds web-issues and pipelines, with one batch each. An Indexing Run of the Source kinds has begun, and a second
     * process records a Cancellation before the first update of the run snapshot.
     */
    private fun StartIndexingRunUseCaseFixture.givenACancellationBeforeTheFirstUpdate(kinds: SelectedSourceKinds) {
        givenProject(webIssues, pipelines)
        givenWebIssuesHolds("#1")
        ci.sequences[pipelines.id] = aBatchSequence(anItemBatch(pipelines, EntityKind.PIPELINE_RUN, listOf("101")))
        useCase.start(projectId, kinds, RunMode.FULL, null, null)
        cancelRun()
    }
}
