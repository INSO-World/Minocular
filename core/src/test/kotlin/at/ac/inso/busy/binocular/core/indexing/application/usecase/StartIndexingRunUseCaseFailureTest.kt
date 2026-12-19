package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SourceOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.SourceSummary
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.aVcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.anItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.assertReadStoppedAfter
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asExecutor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Proves how the class `StartIndexingRunUseCase` ends an Indexing Run that a Call outcome or an exception stops: `indexing.md`,
 * section "Reaction to a Call outcome", and invariant 6 of section "Invariants"; the notes below the diagrams of `indexing-run.md`
 * on the Run summary of a failed Indexing Run; ADR 0007, rows 2 and 3, and amendment of 2026-12-09. Each test runs the Indexing Run
 * on a `StandardTestDispatcher` (`core/README.md`, rule 9).
 */
class StartIndexingRunUseCaseFailureTest {
    private val fixture = StartIndexingRunUseCaseFixture()

    @Test
    fun `a Walk that fails after batch 1 of 3 leaves the Checkpoint of the Ref at its value before the Walk`() =
        fixture.runTest {
            // The Walk fails with a Call outcome, which ends the Indexing Run without an exception (ADR 0007, row 2).
            givenProject(backendGit)
            givenMainAnswersAtBatch2Of3(CallOutcome.Unavailable)

            startAndRun(vcsOnly)

            assertEquals(emptyList(), factLog.appended.mapNotNull { it.checkpoint })
        }

    @Test
    fun `a Call outcome ends the Indexing Run as Failed with the warning of the Call outcome as the reason`() =
        fixture.runTest {
            // Until `core` reacts to each Call outcome as `indexing.md`, section "Reaction to a Call outcome", states, every Call
            // outcome ends the Indexing Run as Failed.
            givenProject(backendGit)
            givenOneRef()
            vcs.walks[main] =
                FakeBatches(
                    listOf(
                        { CallResult.Success(aVcsBatch(backendGit, listOf(commitB))) },
                        { CallResult.Failure(CallOutcome.Unavailable) },
                    ),
                )

            startAndRun(vcsOnly)

            val reason = "Source backend-git answered with the Call outcome Unavailable, which ends the Indexing Run"
            val sources = listOf(SourceSummary(backendGit.id, null, 1, mapOf(EntityKind.COMMIT to 1L), SourceOutcome.CHANGES, emptyList()))
            assertEquals(RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.VCS), reason), registry.summaries.single())
        }

    @Test
    fun `a Call outcome records a warning that names the Source and the Call outcome in the run snapshot`() =
        fixture.runTest {
            givenProject(backendGit)
            givenMainAnswersAtBatch2Of3(CallOutcome.Unavailable)

            startAndRun(vcsOnly)

            val warning = "Source backend-git answered with the Call outcome Unavailable, which ends the Indexing Run"
            assertEquals(listOf(warning), registry.snapshots.last().warnings)
        }

    @Test
    fun `a Call outcome stops the read of the Source at the batch that answers the Call outcome`() =
        fixture.runTest {
            givenProject(backendGit)
            val walk = givenMainAnswersAtBatch2Of3(CallOutcome.Unavailable)

            startAndRun(vcsOnly)

            assertReadStoppedAfter(2, walk)
        }

    @Test
    fun `a Call outcome of one Source stops each other Source at its next boundary between two batches`() =
        fixture.runTest {
            // `indexing.md`, section "Reaction to a Call outcome", the example: web-issues answers Unauthorized while backend-git walks
            // main. On the single thread of the StandardTestDispatcher, backend-git stores batch 1 and then waits for its turn.
            givenProject(backendGit, webIssues)
            val walk = givenMainWalks(listOf(commitB, commitA, commitC))
            its.sequences[webIssues.id] = FakeBatches(listOf({ CallResult.Failure(CallOutcome.Unauthorized) }))

            startAndRun(vcsAndIts)

            assertReadStoppedAfter(1, walk)
        }

    @Test
    fun `the Run summary of a failed Indexing Run names each started Source, with no range examined for a Source not read to its end`() =
        fixture.runTest {
            // `indexing-run.md`, the decision of 2026-12-07 on the Run summary of a failed Indexing Run, the example.
            givenProject(backendGit, webIssues)
            givenMainWalks(listOf(commitB, commitA))
            its.sequences[webIssues.id] = FakeBatches(listOf({ CallResult.Failure(CallOutcome.Unauthorized) }))

            startAndRun(vcsAndIts)

            val reason = "Source web-issues answered with the Call outcome Unauthorized, which ends the Indexing Run"
            val noItem = listOf("Source web-issues: the Indexing Run examined no item")
            val sources =
                listOf(
                    SourceSummary(backendGit.id, null, 1, mapOf(EntityKind.COMMIT to 1L), SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(webIssues.id, null, 0, emptyMap(), SourceOutcome.NOTHING_EXAMINED, noItem),
                )
            assertEquals(
                RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.VCS, SourceKind.ITS), reason),
                registry.summaries.single()
            )
        }

    @Test
    fun `an exception of a port ends the Indexing Run as Failed with the exception as the reason`() =
        with(fixture) {
            // ADR 0007, row 3. The exception ends in the uncaught-exception handler (ADR 0007, amendment of 2026-11-30), so runTest throws
            // the exception at its end.
            givenProject(backendGit)
            givenMainWalks(listOf(commitB, commitA))
            factLog.beforeAppend(2) { throw IllegalStateException("disk full") }

            assertFailsWith<IllegalStateException> { runTest { startAndRun(vcsOnly) } }

            val sources = listOf(SourceSummary(backendGit.id, null, 1, mapOf(EntityKind.COMMIT to 1L), SourceOutcome.CHANGES, emptyList()))
            val reason = "java.lang.IllegalStateException: disk full"
            assertEquals(RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.VCS), reason), registry.summaries.single())
        }

    @Test
    fun `core throws an exception of a port again`() =
        with(fixture) {
            givenProject(backendGit)
            givenMainWalks(listOf(commitB, commitA))
            factLog.beforeAppend(2) { throw IllegalStateException("disk full") }

            val error = assertFailsWith<IllegalStateException> { runTest { startAndRun(vcsOnly) } }

            assertEquals("disk full", error.message)
        }

    @Test
    fun `an exception of a port stops the read of the Source`() =
        with(fixture) {
            givenProject(backendGit)
            val walk = givenMainWalks(listOf(commitB, commitA, commitC))
            factLog.beforeAppend(2) { throw IllegalStateException("disk full") }

            assertFailsWith<IllegalStateException> { runTest { startAndRun(vcsOnly) } }

            assertReadStoppedAfter(2, walk)
        }

    @Test
    fun `when the finish of a failed Indexing Run fails as well, core throws the first exception with the second one as suppressed`() =
        with(fixture) {
            givenProject(backendGit)
            givenMainWalks(listOf(commitB))
            factLog.beforeAppend(1) { throw IllegalStateException("disk full") }
            registry.finishFailure = IllegalStateException("connection lost")

            val error = assertFailsWith<IllegalStateException> { runTest { startAndRun(vcsOnly) } }

            assertEquals("disk full", error.message)
            assertTrue(error.suppressedOfChain().any { it.message == "connection lost" }, error.stackTraceToString())
        }

    @Test
    fun `a cancelled coroutine of the Indexing Run stops the read of the Source`() =
        fixture.runTest {
            // ADR 0007, amendment of 2026-12-09. The coroutine of the Indexing Run is cancelled while web-issues appends batch 2 of 3.
            givenProject(webIssues)
            val sequence = givenWebIssuesHolds("#1", "#2", "#3")
            val jobs = JobRecordingDispatcher(dispatcher)
            val recordingUseCase = useCaseOn(jobs.asExecutor())
            factLog.beforeAppend(2) { jobs.runJob().cancel() }

            startAndRun(itsOnly, useCase = recordingUseCase)

            assertReadStoppedAfter(2, sequence)
        }

    @Test
    fun `a cancelled coroutine of the Indexing Run finishes nothing`() =
        fixture.runTest {
            // ADR 0007, amendment of 2026-12-09: the next begin of the Project marks the Indexing Run Interrupted once its Run lease
            // expires.
            givenProject(webIssues)
            givenWebIssuesHolds("#1", "#2", "#3")
            val jobs = JobRecordingDispatcher(dispatcher)
            val recordingUseCase = useCaseOn(jobs.asExecutor())
            factLog.beforeAppend(2) { jobs.runJob().cancel() }

            startAndRun(itsOnly, useCase = recordingUseCase)

            assertTrue("finish" !in calls)
        }

    @Test
    fun `a CancellationException that a port throws while the coroutine of the Indexing Run is active ends the Indexing Run as Failed`() =
        fixture.runTest {
            // ADR 0007, row 3, and amendment of 2026-12-09: only a cancelled coroutine of the Indexing Run finishes nothing. The first
            // update of the run snapshot runs in the coroutine of the Indexing Run, before any Source reads.
            givenProject(webIssues)
            givenWebIssuesHolds("#1")
            registry.atUpdate({ true }) { throw CancellationException("the store closed") }

            startAndRun(itsOnly)

            val reason = "java.util.concurrent.CancellationException: the store closed"
            assertEquals(RunSummary(runId, RunEnd.FAILED, emptyList(), setOf(SourceKind.ITS), reason), registry.summaries.single())
        }

    @Test
    fun `a CancellationException that a port throws while a Source reads ends the Indexing Run as Failed`() =
        fixture.runTest {
            // backend-git and web-issues take turns after each batch, so backend-git has stored 2 batches when the append of batch 2
            // of web-issues throws.
            givenProject(backendGit, webIssues)
            givenMainWalks(listOf(commitB, commitA, commitC))
            givenWebIssuesHolds("#1", "#2")
            factLog.beforeAppend(2, webIssues.id) { throw CancellationException("the store closed") }

            startAndRun(vcsAndIts)

            val sources =
                listOf(
                    SourceSummary(backendGit.id, null, 2, mapOf(EntityKind.COMMIT to 2L), SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()),
                )
            val reason = "java.util.concurrent.CancellationException: the store closed"
            assertEquals(
                RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.VCS, SourceKind.ITS), reason),
                registry.summaries.single()
            )
        }

    @Test
    fun `a CancellationException that a port throws while a Source reads stops each other Source at its next boundary`() =
        fixture.runTest {
            givenProject(backendGit, webIssues)
            val walk = givenMainWalks(listOf(commitB, commitA, commitC))
            givenWebIssuesHolds("#1", "#2")
            factLog.beforeAppend(2, webIssues.id) { throw CancellationException("the store closed") }

            startAndRun(vcsAndIts)

            assertReadStoppedAfter(2, walk)
        }

    @Test
    fun `an Indexing Run that fails stops no later Indexing Run of the same StartIndexingRunUseCase`() =
        with(fixture) {
            // `app` builds one `StartIndexingRunUseCase` for every Project, and all Indexing Runs share its coroutine scope. The exception
            // of R7 must not cancel that scope, or every later Indexing Run would begin and never read.
            givenProject(backendGit)
            givenOneRef()
            vcs.walks[main] = FakeBatches<VcsBatch>(listOf({ throw IllegalStateException("the Walk of main broke") }))
            // runTest throws the exception of R7 at its end.
            assertFailsWith<IllegalStateException> { runTest { startAndRun(vcsOnly) } }
            registry.runId = IndexingRunId("R8")
            givenMainWalks(listOf(commitB))

            runTest { startAndRun(vcsOnly) }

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
            val r8 = RunSummary(IndexingRunId("R8"), RunEnd.COMPLETED, sources, emptySet(), null)
            assertEquals(r8, registry.summaries.single { it.runId == IndexingRunId("R8") })
        }

    @Test
    fun `when the close of a sequence throws after a Call outcome, the Indexing Run ends as Failed with the exception as the reason`() =
        with(fixture) {
            // `indexing.md`, section "Cancellation", the decision of 2026-12-15: an exception of a port after a Call outcome decides the
            // end. `core` closes the sequence when the Call outcome stops the Indexing Run.
            givenProject(webIssues)
            val issues =
                FakeBatches<ItemBatch>(
                    listOf(
                        { CallResult.Success(anItemBatch(webIssues, items = listOf("#1"))) },
                        { CallResult.Failure(CallOutcome.Unauthorized) },
                    ),
                )
            issues.onClose = { throw IllegalStateException("connection reset") }
            its.sequences[webIssues.id] = issues

            assertFailsWith<IllegalStateException> { runTest { startAndRun(itsOnly) } }

            val sources = listOf(SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()))
            val reason = "java.lang.IllegalStateException: connection reset"
            assertEquals(RunSummary(runId, RunEnd.FAILED, sources, setOf(SourceKind.ITS), reason), registry.summaries.single())
        }

    /**
     * backend-git holds the one Ref main, and the Walk of main answers batch 1 with commitB, the Call outcome at batch 2, and batch 3
     * with commitA. Returns the Walk.
     */
    private fun StartIndexingRunUseCaseFixture.givenMainAnswersAtBatch2Of3(outcome: CallOutcome): FakeBatches<VcsBatch> {
        givenOneRef()
        val walk =
            FakeBatches<VcsBatch>(
                listOf(
                    { CallResult.Success(aVcsBatch(backendGit, listOf(commitB))) },
                    { CallResult.Failure(outcome) },
                    { CallResult.Success(aVcsBatch(backendGit, listOf(commitA))) },
                ),
            )
        vcs.walks[main] = walk
        return walk
    }

    /** The suppressed exceptions of the exception and of each cause: a coroutine may throw a copy that has the exception as its cause. */
    private fun Throwable.suppressedOfChain(): List<Throwable> =
        generateSequence(this) {
            it.cause
        }.flatMap { it.suppressed.asSequence() }.toList()
}
