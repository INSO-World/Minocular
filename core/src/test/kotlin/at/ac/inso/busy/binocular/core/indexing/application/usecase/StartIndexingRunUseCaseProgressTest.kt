package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildProgress
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildState
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.SourceKindProgress
import at.ac.inso.busy.binocular.core.indexing.domain.SourceOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.SourceSummary
import at.ac.inso.busy.binocular.core.indexing.domain.aBatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.aVcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.anItemBatch
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Proves how the class `StartIndexingRunUseCase` reports the progress of an Indexing Run that no Call outcome, no exception, no
 * Cancellation and no lost Run lease stops: the run snapshot and the Run summary of `indexing-run.md`, and the warnings of
 * `indexing.md`, section "Reading the Sources". Each test runs the Indexing Run on a `StandardTestDispatcher` (`core/README.md`,
 * rule 9).
 */
class StartIndexingRunUseCaseProgressTest {
    private val startedAt = Instant.parse("2026-12-04T10:00:00.123Z")

    // The Clock reads below the millisecond; `core` truncates every point in time to milliseconds (`core/README.md`, rule 6).
    private val fixture = StartIndexingRunUseCaseFixture(clockStart = Instant.parse("2026-12-04T10:00:00.123456Z"))

    @Test
    fun `the run snapshot shows only the selected Source kinds, in the order VCS, ITS, CI`() =
        fixture.runTest {
            givenEachSourceHoldsOneItem()

            startAndRun(SelectedSourceKinds(setOf(SourceKind.CI, SourceKind.VCS)))

            assertEquals(
                listOf(SourceKind.VCS, SourceKind.CI),
                registry.snapshots
                    .last()
                    .kinds
                    .map { it.kind }
            )
        }

    @Test
    fun `an Indexing Run updates the run snapshot after each stored batch`() =
        fixture.runTest {
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                aBatchSequence(anItemBatch(webIssues, items = listOf("#1", "#2")), anItemBatch(webIssues, items = listOf("#3")))

            startAndRun(itsOnly)

            assertEquals(listOf(2L, 3L), snapshotsAfterEachAppend().map { it.kind(SourceKind.ITS).itemsRead })
        }

    @Test
    fun `a VCS batch counts each Commit with a Fact and each Commit stub as one item`() =
        fixture.runTest {
            givenProject(backendGit)
            givenOneRef()
            vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB), listOf(CommitStub(commitA, emptyList()))))

            startAndRun(vcsOnly)

            assertEquals(
                2L,
                registry.snapshots
                    .last()
                    .kind(SourceKind.VCS)
                    .itemsRead
            )
        }

    @ParameterizedTest(name = "Index window {0}")
    @MethodSource("at.ac.inso.busy.binocular.core.indexing.application.usecase.StartIndexingRunUseCaseFixture#indexWindows")
    fun `the Run summary names the Index window that the begin answers as the range examined of each Source`(window: IndexWindow) =
        fixture.runTest {
            givenProject(backendGit, appIssues, webIssues, pipelines)
            registry.answer = RunStart.Started(runId, window)
            givenEachSourceHoldsOneItem()

            startAndRun()

            assertEquals(
                List(4) { window },
                registry.summaries
                    .single()
                    .sources
                    .map { it.rangeExamined }
            )
        }

    @Test
    fun `a Source that examines no item records a warning in the run snapshot`() =
        fixture.runTest {
            givenProject(webIssues)
            givenWebIssuesHolds()

            startAndRun(itsOnly)

            assertEquals(listOf("Source web-issues: the Indexing Run examined no item"), registry.snapshots.last().warnings)
        }

    @Test
    fun `the Run summary names a Source that examines no item with the outcome NOTHING_EXAMINED and a warning`() =
        fixture.runTest {
            givenProject(webIssues)
            givenWebIssuesHolds()

            startAndRun(itsOnly)

            val warning = "Source web-issues: the Indexing Run examined no item"
            val expected =
                SourceSummary(webIssues.id, IndexWindow.AllHistory, 0, emptyMap(), SourceOutcome.NOTHING_EXAMINED, listOf(warning))
            assertEquals(
                expected,
                registry.summaries
                    .single()
                    .sources
                    .single()
            )
        }

    @Test
    fun `a VCS Source without a Ref records a warning`() =
        fixture.runTest {
            givenProject(backendGit)
            vcs.refs[backendGit.id] = CallResult.Success(emptyList())

            startAndRun(vcsOnly)

            assertEquals(listOf("Source backend-git: the Indexing Run examined no item"), registry.snapshots.last().warnings)
        }

    @Test
    fun `a selected Source kind without a Source of the Project records a warning in the run snapshot`() =
        fixture.runTest {
            givenProject(backendGit)
            givenMainWalks(listOf(commitB))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.CI)))

            assertEquals(listOf("Project P holds no Source of the Source kind CI"), registry.snapshots.first().warnings)
        }

    @Test
    fun `the Run summary names a selected Source kind without a Source of the Project as not read`() =
        fixture.runTest {
            givenProject(backendGit)
            givenMainWalks(listOf(commitB))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.CI)))

            assertEquals(setOf(SourceKind.CI), registry.summaries.single().kindsNotRead)
        }

    @Test
    fun `a selected Source kind without a Source of the Project stays waiting`() =
        fixture.runTest {
            givenProject(backendGit)
            givenMainWalks(listOf(commitB))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.CI)))

            assertEquals(
                KindState.WAITING,
                registry.snapshots
                    .last()
                    .kind(SourceKind.CI)
                    .state
            )
        }

    @Test
    fun `an Indexing Run ends with a Run summary of each Source in the start order`() =
        fixture.runTest {
            // The configuration lists the Sources in another order than the start order.
            givenProject(webIssues, backendGit, pipelines, appIssues)
            givenOneRef()
            vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB, commitA)))
            // A Note is no item (`indexing.md`, section "Reading the Sources", rule 3), so web-issues examines 1 item.
            its.sequences[webIssues.id] =
                aBatchSequence(anItemBatch(webIssues, items = listOf("#1")), anItemBatch(webIssues, EntityKind.NOTE, listOf("n1")))
            its.sequences[appIssues.id] = aBatchSequence(anItemBatch(appIssues, items = emptyList()))
            ci.sequences[pipelines.id] = aBatchSequence(anItemBatch(pipelines, EntityKind.PIPELINE_RUN, listOf("101", "102")))

            startAndRun()

            val all = IndexWindow.AllHistory
            val webFacts = mapOf(EntityKind.ISSUE to 1L, EntityKind.NOTE to 1L)
            val noItem = listOf("Source app-issues: the Indexing Run examined no item")
            val sources =
                listOf(
                    SourceSummary(backendGit.id, all, 2, mapOf(EntityKind.COMMIT to 2L), SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(appIssues.id, all, 0, emptyMap(), SourceOutcome.NOTHING_EXAMINED, noItem),
                    SourceSummary(webIssues.id, all, 1, webFacts, SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(pipelines.id, all, 2, mapOf(EntityKind.PIPELINE_RUN to 2L), SourceOutcome.CHANGES, emptyList()),
                )
            assertEquals(RunSummary(runId, RunEnd.COMPLETED, sources, emptySet(), null), registry.summaries.single())
        }

    @Test
    fun `the first run snapshot shows each selected Source kind waiting`() =
        fixture.runTest {
            givenEachSourceHoldsOneItem()

            startAndRun()

            val waiting =
                listOf(
                    SourceKind.VCS,
                    SourceKind.ITS,
                    SourceKind.CI
                ).map { SourceKindProgress(it, KindState.WAITING, 0, null, null) }
            val expected =
                RunSnapshot(ActiveWork.Run(runId), projectId, waiting, RebuildProgress(RebuildState.WAITING, 0, null), emptyList())
            assertEquals(expected, registry.snapshots.first())
        }

    @Test
    fun `the run snapshot shows a Source kind reading from the start of its first Source`() =
        fixture.runTest {
            givenProject(backendGit, appIssues, webIssues, pipelines)
            givenEachSourceHoldsOneItem()

            startAndRun()

            // app-issues, the first ITS Source, starts after backend-git has stored its first batch, while backend-git still reads.
            val atStartOfAppIssues = snapshotOfCall(calls.indexOf("read app-issues") - 1)
            val expected =
                listOf(
                    SourceKindProgress(SourceKind.VCS, KindState.READING, 1, null, null),
                    SourceKindProgress(SourceKind.ITS, KindState.READING, 0, null, null),
                    SourceKindProgress(SourceKind.CI, KindState.WAITING, 0, null, null),
                )
            assertEquals(expected, atStartOfAppIssues.kinds)
        }

    @Test
    fun `the last run snapshot shows each Source kind done as of the start of the Indexing Run`() =
        fixture.runTest {
            givenProject(backendGit, appIssues, webIssues, pipelines)
            givenEachSourceHoldsOneItem()

            startAndRun()

            val done =
                listOf(
                    SourceKindProgress(SourceKind.VCS, KindState.DONE, 1, null, startedAt),
                    SourceKindProgress(SourceKind.ITS, KindState.DONE, 2, null, startedAt),
                    SourceKindProgress(SourceKind.CI, KindState.DONE, 1, null, startedAt),
                )
            val expected = RunSnapshot(ActiveWork.Run(runId), projectId, done, RebuildProgress(RebuildState.WAITING, 0, null), emptyList())
            assertEquals(expected, registry.snapshots.last())
        }

    @Test
    fun `a Source kind is done only when its last Source is read`() =
        fixture.runTest {
            givenProject(webIssues, appIssues)
            its.sequences[appIssues.id] = aBatchSequence(anItemBatch(appIssues, items = listOf("#1")))
            givenWebIssuesHolds("#2", "#3")

            startAndRun(itsOnly)

            // app-issues ends after its 1 batch, while web-issues still reads its second batch, so ITS is done with 3 items read.
            val firstDone = registry.snapshots.first { it.kind(SourceKind.ITS).state == KindState.DONE }
            assertEquals(3L, firstDone.kind(SourceKind.ITS).itemsRead)
        }

    @Test
    fun `the Provider total of a Source kind is the sum of the latest Provider total of each Source of the kind`() =
        fixture.runTest {
            givenProject(webIssues, appIssues, pipelines)
            its.sequences[webIssues.id] =
                aBatchSequence(
                    anItemBatch(webIssues, items = listOf("#1"), providerTotal = 10),
                    anItemBatch(webIssues, items = listOf("#2"), providerTotal = 12),
                )
            its.sequences[appIssues.id] =
                aBatchSequence(
                    anItemBatch(appIssues, items = listOf("#1"), providerTotal = 5),
                    anItemBatch(appIssues, items = listOf("#2"), providerTotal = null),
                )
            ci.sequences[pipelines.id] = aBatchSequence(anItemBatch(pipelines, EntityKind.PIPELINE_RUN, listOf("101")))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.ITS, SourceKind.CI)))

            // The Sources start in the order app-issues, web-issues and pipelines, and take turns after each batch.
            assertEquals(listOf(5L, 15L, 15L, 15L, 17L), snapshotsAfterEachAppend().map { it.kind(SourceKind.ITS).providerTotal })
        }

    @Test
    fun `a Source kind whose Sources state no Provider total shows no Provider total`() =
        fixture.runTest {
            givenProject(pipelines)
            ci.sequences[pipelines.id] =
                aBatchSequence(anItemBatch(pipelines, EntityKind.PIPELINE_RUN, listOf("101"), providerTotal = null))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.CI)))

            assertNull(
                registry.snapshots
                    .last()
                    .kind(SourceKind.CI)
                    .providerTotal
            )
        }

    /** The run snapshot that the call at the index of the list of calls wrote; that call must be "snapshot". */
    private fun StartIndexingRunUseCaseFixture.snapshotOfCall(index: Int): RunSnapshot {
        check(calls[index] == "snapshot") { "call $index is ${calls[index]}, not snapshot" }
        return registry.snapshots[calls.take(index + 1).count { it == "snapshot" } - 1]
    }

    /** The run snapshot of the update that follows each append, in the order of the appends. */
    private fun StartIndexingRunUseCaseFixture.snapshotsAfterEachAppend(): List<RunSnapshot> =
        calls.indices.filter { calls[it] == "append" }.map { snapshotOfCall(it + 1) }
}
