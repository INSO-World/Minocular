package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeCiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeFactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeVcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildProgress
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildState
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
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
import at.ac.inso.busy.binocular.core.project.application.port.outbound.FakeProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.aProject
import at.ac.inso.busy.binocular.core.project.domain.aSource
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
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
@OptIn(ExperimentalCoroutinesApi::class)
class StartIndexingRunUseCaseProgressTest {
    private val projectId = ProjectId("P")
    private val runId = IndexingRunId("R7")
    private val allKinds = SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI))
    private val vcsOnly = SelectedSourceKinds(setOf(SourceKind.VCS))
    private val itsOnly = SelectedSourceKinds(setOf(SourceKind.ITS))

    private val webIssues = aSource("web-issues", SourceKind.ITS)
    private val backendGit = aSource("backend-git", SourceKind.VCS)
    private val pipelines = aSource("pipelines", SourceKind.CI)
    private val appIssues = aSource("app-issues", SourceKind.ITS)

    private val main = Branch.Key(backendGit.id, "main")
    private val commitA = Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")
    private val commitB = Commit.Key("9fceb02d0ae598e95dc970b74767f19372d61af8")

    // The Clock reads below the millisecond; `core` truncates every point in time to milliseconds (`core/README.md`, rule 6).
    private val clock = MutableClock(Instant.parse("2026-12-04T10:00:00.123456Z"))
    private val startedAt = Instant.parse("2026-12-04T10:00:00.123Z")

    private val calls = concurrentList<String>()
    private val registry = FakeRunRegistry(calls, clock)
    private val factLog = FakeFactLog(calls)
    private val vcs = FakeVcsSource(calls)
    private val its = FakeItsSource(calls)
    private val ci = FakeCiSource(calls)

    // The Project configuration lists the Sources in this order. The start order is backend-git, app-issues, web-issues and
    // pipelines (`indexing.md`, section "Reading the Sources", rule 1).
    private val catalog = FakeProjectCatalog(aProject(listOf(webIssues, backendGit, pipelines, appIssues)))

    private val dispatcher = StandardTestDispatcher()
    private val useCase = StartIndexingRunUseCase(catalog, registry, factLog, vcs, its, ci, clock, dispatcher.asExecutor())

    @Test
    fun `the run snapshot shows only the selected Source kinds, in the order VCS, ITS, CI`() =
        runTest(dispatcher) {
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
        runTest(dispatcher) {
            givenProject(webIssues)
            its.sequences[webIssues.id] =
                aBatchSequence(anItemBatch(webIssues, items = listOf("#1", "#2")), anItemBatch(webIssues, items = listOf("#3")))

            startAndRun(itsOnly)

            assertEquals(listOf(2L, 3L), snapshotsAfterEachAppend().map { it.kind(SourceKind.ITS).itemsRead })
        }

    @Test
    fun `a VCS batch counts each Commit with a Fact and each Commit stub as one item`() =
        runTest(dispatcher) {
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
    @MethodSource("at.ac.inso.busy.binocular.core.indexing.application.usecase.StartIndexingRunUseCaseTest#indexWindows")
    fun `the Run summary names the Index window that the begin answers as the range examined of each Source`(window: IndexWindow) =
        runTest(dispatcher) {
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
        runTest(dispatcher) {
            givenProject(webIssues)
            its.sequences[webIssues.id] = aBatchSequence()

            startAndRun(itsOnly)

            assertEquals(listOf("Source web-issues: the Indexing Run examined no item"), registry.snapshots.last().warnings)
        }

    @Test
    fun `the Run summary names a Source that examines no item with the outcome NOTHING_EXAMINED and a warning`() =
        runTest(dispatcher) {
            givenProject(webIssues)
            its.sequences[webIssues.id] = aBatchSequence()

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
        runTest(dispatcher) {
            givenProject(backendGit)
            vcs.refs[backendGit.id] = CallResult.Success(emptyList())

            startAndRun(vcsOnly)

            assertEquals(listOf("Source backend-git: the Indexing Run examined no item"), registry.snapshots.last().warnings)
        }

    @Test
    fun `a selected Source kind without a Source of the Project records a warning in the run snapshot`() =
        runTest(dispatcher) {
            givenProject(backendGit)
            givenOneRef()
            vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB)))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.CI)))

            assertEquals(listOf("Project P holds no Source of the Source kind CI"), registry.snapshots.first().warnings)
        }

    @Test
    fun `the Run summary names a selected Source kind without a Source of the Project as not read`() =
        runTest(dispatcher) {
            givenProject(backendGit)
            givenOneRef()
            vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB)))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.CI)))

            assertEquals(setOf(SourceKind.CI), registry.summaries.single().kindsNotRead)
        }

    @Test
    fun `a selected Source kind without a Source of the Project stays waiting`() =
        runTest(dispatcher) {
            givenProject(backendGit)
            givenOneRef()
            vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB)))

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
        runTest(dispatcher) {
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
        runTest(dispatcher) {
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
        runTest(dispatcher) {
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
        runTest(dispatcher) {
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
        runTest(dispatcher) {
            givenProject(webIssues, appIssues)
            its.sequences[appIssues.id] = aBatchSequence(anItemBatch(appIssues, items = listOf("#1")))
            its.sequences[webIssues.id] =
                aBatchSequence(anItemBatch(webIssues, items = listOf("#2")), anItemBatch(webIssues, items = listOf("#3")))

            startAndRun(itsOnly)

            // app-issues ends after its 1 batch, while web-issues still reads its second batch, so ITS is done with 3 items read.
            val firstDone = registry.snapshots.first { it.kind(SourceKind.ITS).state == KindState.DONE }
            assertEquals(3L, firstDone.kind(SourceKind.ITS).itemsRead)
        }

    @Test
    fun `the Provider total of a Source kind is the sum of the latest Provider total of each Source of the kind`() =
        runTest(dispatcher) {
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
        runTest(dispatcher) {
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

    /** Starts an Indexing Run of Project P and runs it until no coroutine has a step left (`core/README.md`, rule 9). */
    private fun TestScope.startAndRun(kinds: SelectedSourceKinds = allKinds): RunStart {
        val start = useCase.start(projectId, kinds, RunMode.FULL, null, null)
        advanceUntilIdle()
        return start
    }

    /** Configures Project P with the Sources, in the order of the arguments. */
    private fun givenProject(vararg sources: Source) {
        catalog.configured = listOf(aProject(sources.toList()))
    }

    private fun givenOneRef() {
        vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, commitB)))
    }

    /** Each Source of the Project answers one batch with one item. */
    private fun givenEachSourceHoldsOneItem() {
        givenOneRef()
        vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB)))
        its.sequences[webIssues.id] = aBatchSequence(anItemBatch(webIssues, items = listOf("#1")))
        its.sequences[appIssues.id] = aBatchSequence(anItemBatch(appIssues, items = listOf("#2")))
        ci.sequences[pipelines.id] = aBatchSequence(anItemBatch(pipelines, EntityKind.PIPELINE_RUN, listOf("101")))
    }

    /** The run snapshot that the call at the index of the list of calls wrote; that call must be "snapshot". */
    private fun snapshotOfCall(index: Int): RunSnapshot {
        check(calls[index] == "snapshot") { "call $index is ${calls[index]}, not snapshot" }
        return registry.snapshots[calls.take(index + 1).count { it == "snapshot" } - 1]
    }

    /** The run snapshot of the update that follows each append, in the order of the appends. */
    private fun snapshotsAfterEachAppend(): List<RunSnapshot> =
        calls.indices.filter { calls[it] == "append" }.map { snapshotOfCall(it + 1) }

    private fun RunSnapshot.kind(kind: SourceKind): SourceKindProgress = kinds.single { it.kind == kind }
}
