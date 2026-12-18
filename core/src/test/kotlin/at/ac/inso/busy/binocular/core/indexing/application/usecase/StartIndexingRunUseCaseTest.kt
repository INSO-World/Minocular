package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeCiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeFactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeVcsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.sourceId
import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CiCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.FactBatch
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.ResetCode
import at.ac.inso.busy.binocular.core.indexing.domain.RunBegin
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.aBatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.aRunLease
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
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import at.ac.inso.busy.binocular.core.vcs.domain.Tag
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
 * Proves the class `StartIndexingRunUseCase` from the begin to the end of an Indexing Run that no Call outcome, no exception, no
 * Cancellation and no lost Run lease stops: the sequence diagram of `indexing-run.md`, and `indexing.md`, section "Reading the
 * Sources". Each test runs the Indexing Run on a `StandardTestDispatcher` (`core/README.md`, rule 9).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StartIndexingRunUseCaseTest {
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
    private val v1 = Tag.Key(backendGit.id, "v1")
    private val commitA = Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")
    private val commitB = Commit.Key("9fceb02d0ae598e95dc970b74767f19372d61af8")
    private val commitC = Commit.Key("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391")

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
    fun `a start returns before any Source reads`() =
        runTest(dispatcher) {
            givenEachSourceHoldsOneItem()

            useCase.start(projectId, allKinds, RunMode.FULL, null, null)

            assertEquals(listOf("begin"), calls)
        }

    @ParameterizedTest(name = "answer {0}")
    @MethodSource("answersOfTheBegin")
    fun `a start returns the answer of the begin`(answer: RunBegin) =
        runTest(dispatcher) {
            givenEachSourceHoldsOneItem()
            registry.answer = answer

            val start = useCase.start(projectId, allKinds, RunMode.FULL, null, null)

            assertEquals(answer, start)
        }

    @ParameterizedTest(name = "answer {0}")
    @MethodSource("answersThatStartNoRun")
    fun `a begin that starts no Indexing Run reads no Source`(answer: RunBegin) =
        runTest(dispatcher) {
            givenEachSourceHoldsOneItem()
            registry.answer = answer

            startAndRun()

            assertEquals(emptyList(), reads())
        }

    @Test
    fun `the begin receives the request and a Run lease that ends 2 min after the start`() =
        runTest(dispatcher) {
            val window = IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), null)
            // An answer that starts no Indexing Run, so that the test needs no Source.
            registry.answer = RunStart.AlreadyActive(ActiveWork.Run(IndexingRunId("R6")))

            useCase.start(projectId, allKinds, RunMode.INCREMENTAL, window, ResetCode("c0ffee"))

            val lease = aRunLease(startedAt, Instant.parse("2026-12-04T10:02:00.123Z"))
            val begin = FakeRunRegistry.Begin(projectId, allKinds, RunMode.INCREMENTAL, window, ResetCode("c0ffee"), lease)
            assertEquals(listOf(begin), registry.begins)
        }

    @Test
    fun `a start without an Index window passes no Index window to the begin`() =
        runTest(dispatcher) {
            givenEachSourceHoldsOneItem()

            startAndRun(window = null)

            assertNull(registry.begins.single().window)
        }

    @Test
    fun `a start for a Project that the ProjectCatalog does not hold returns UnknownProject with the id of the Project`() =
        runTest(dispatcher) {
            val start = useCase.start(ProjectId("Q"), allKinds, RunMode.FULL, null, null)

            assertEquals(RunStart.UnknownProject(ProjectId("Q")), start)
        }

    @Test
    fun `a start for a Project that the ProjectCatalog does not hold begins no Indexing Run`() =
        runTest(dispatcher) {
            useCase.start(ProjectId("Q"), allKinds, RunMode.FULL, null, null)

            assertEquals(emptyList(), registry.begins)
        }

    @Test
    fun `an Indexing Run starts the Sources in the order VCS, ITS, CI, and within a Source kind in the order of the Source ids`() =
        runTest(dispatcher) {
            givenEachSourceHoldsOneItem()

            startAndRun()

            assertEquals(listOf("walk backend-git main", "read app-issues", "read web-issues", "read pipelines"), reads())
        }

    @Test
    fun `the Sources read in parallel, so a Source that starts later reads before an earlier Source ends`() =
        runTest(dispatcher) {
            givenProject(backendGit, webIssues)
            givenOneRef()
            vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB)), aVcsBatch(backendGit, listOf(commitA)))
            its.sequences[webIssues.id] =
                aBatchSequence(anItemBatch(webIssues, items = listOf("#1")), anItemBatch(webIssues, items = listOf("#2")))

            startAndRun()

            // On the single thread of the StandardTestDispatcher, the Sources take turns after each stored batch. The last batch of
            // backend-git holds the Checkpoint of main.
            val sourcesOfTheAppends = listOf(backendGit.id, webIssues.id, backendGit.id, webIssues.id, backendGit.id)
            assertEquals(sourcesOfTheAppends, factLog.appended.map { it.sourceId() })
        }

    @Test
    fun `an Indexing Run reads no Source of a Source kind that the user did not select`() =
        runTest(dispatcher) {
            givenEachSourceHoldsOneItem()

            startAndRun(SelectedSourceKinds(setOf(SourceKind.CI, SourceKind.VCS)))

            assertEquals(listOf("walk backend-git main", "read pipelines"), reads())
        }

    @Test
    fun `an Indexing Run stores each batch of a Source with its Checkpoint, under its Project and its Indexing Run`() =
        runTest(dispatcher) {
            givenProject(webIssues)
            val first = anItemBatch(webIssues, items = listOf("#1", "#2"), reachedUpTo = Instant.parse("2026-11-20T10:00:00Z"))
            val second = anItemBatch(webIssues, items = listOf("#3"), reachedUpTo = Instant.parse("2026-11-21T10:00:00Z"))
            its.sequences[webIssues.id] = aBatchSequence(first, second)

            startAndRun(itsOnly)

            val stored =
                listOf(
                    FactBatch(projectId, first.facts, checkpoint = ItsCheckpoint(webIssues.id, first.reachedUpTo)),
                    FactBatch(projectId, second.facts, checkpoint = ItsCheckpoint(webIssues.id, second.reachedUpTo)),
                )
            assertEquals(stored, factLog.appended)
            assertEquals(listOf(runId, runId), factLog.runIds)
        }

    @Test
    fun `a stored VCS batch holds the Facts, the Commit stubs and the Blobs of the batch of the Walk`() =
        runTest(dispatcher) {
            givenProject(backendGit)
            givenOneRef()
            val blob = Blob(projectId, Blob.Key("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391"), "fun main() {}".toByteArray(Charsets.UTF_8))
            val batch = aVcsBatch(backendGit, listOf(commitB), listOf(CommitStub(commitA, emptyList())), listOf(blob))
            vcs.walks[main] = aBatchSequence(batch)

            startAndRun(vcsOnly)

            assertEquals(FactBatch(projectId, batch.facts, batch.commitStubs, batch.blobs), factLog.appended.first())
        }

    @Test
    fun `a complete Walk appends the Checkpoint of its Ref after its last batch, and no batch of the Walk carries a Checkpoint`() =
        runTest(dispatcher) {
            givenProject(backendGit)
            vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, commitB), RefHead(v1, commitC)))
            val mainBatch1 = aVcsBatch(backendGit, listOf(commitB))
            val mainBatch2 = aVcsBatch(backendGit, listOf(commitA))
            val v1Batch = aVcsBatch(backendGit, listOf(commitC))
            vcs.walks[main] = aBatchSequence(mainBatch1, mainBatch2)
            vcs.walks[v1] = aBatchSequence(v1Batch)

            startAndRun(vcsOnly)

            val stored =
                listOf(
                    FactBatch(projectId, mainBatch1.facts),
                    FactBatch(projectId, mainBatch2.facts),
                    FactBatch(projectId, emptyList(), checkpoint = VcsCheckpoint(main, commitB)),
                    FactBatch(projectId, v1Batch.facts),
                    FactBatch(projectId, emptyList(), checkpoint = VcsCheckpoint(v1, commitC)),
                )
            assertEquals(stored, factLog.appended)
        }

    @Test
    fun `each batch of an ITS Source and of a CI Source carries the Checkpoint of the point in time that the batch reached`() =
        runTest(dispatcher) {
            givenProject(webIssues, pipelines)
            val its1 = Instant.parse("2026-11-01T08:00:00Z")
            val its2 = Instant.parse("2026-11-02T08:00:00Z")
            val ci1 = Instant.parse("2026-11-03T08:00:00Z")
            its.sequences[webIssues.id] =
                aBatchSequence(
                    anItemBatch(webIssues, items = listOf("#1"), reachedUpTo = its1),
                    anItemBatch(webIssues, items = listOf("#2"), reachedUpTo = its2),
                )
            ci.sequences[pipelines.id] = aBatchSequence(anItemBatch(pipelines, EntityKind.PIPELINE_RUN, listOf("101"), reachedUpTo = ci1))

            startAndRun(SelectedSourceKinds(setOf(SourceKind.ITS, SourceKind.CI)))

            // The two Sources read in parallel and take turns after each batch.
            assertEquals(
                listOf(ItsCheckpoint(webIssues.id, its1), CiCheckpoint(pipelines.id, ci1), ItsCheckpoint(webIssues.id, its2)),
                factLog.appended.map { it.checkpoint },
            )
        }

    @ParameterizedTest(name = "Index window {0}")
    @MethodSource("indexWindows")
    fun `every read covers the Index window that the begin answers`(window: IndexWindow) =
        runTest(dispatcher) {
            // ADR 0005: the store sets the Index window of the Indexing Run in the begin, also the stored one for a start without one.
            registry.answer = RunStart.Started(runId, window)
            givenEachSourceHoldsOneItem()

            startAndRun()

            assertEquals(List(4) { window }, vcs.windows + its.windows + ci.windows)
        }

    @Test
    fun `an Indexing Run closes each sequence of batches that it read to the end`() =
        runTest(dispatcher) {
            givenEachSourceHoldsOneItem()

            startAndRun()

            assertEquals(List(4) { true }, (vcs.walks.values + its.sequences.values + ci.sequences.values).map { it.closed })
        }

    /** Starts an Indexing Run of Project P and runs it until no coroutine has a step left (`core/README.md`, rule 9). */
    private fun TestScope.startAndRun(
        kinds: SelectedSourceKinds = allKinds,
        window: IndexWindow? = null,
    ): RunStart {
        val start = useCase.start(projectId, kinds, RunMode.FULL, window, null)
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

    /** The calls that read a Source: each Walk and each read of an ITS Source or a CI Source. */
    private fun reads() = calls.filter { it.startsWith("read ") || it.startsWith("walk ") }

    companion object {
        private val runOfThisTest = RunStart.Started(IndexingRunId("R7"), IndexWindow.AllHistory)

        @JvmStatic
        fun answersThatStartNoRun(): List<RunBegin> =
            listOf(
                RunStart.AlreadyActive(ActiveWork.Run(IndexingRunId("R6"))),
                RunStart.WindowMismatch(
                    IndexWindow.AllHistory,
                    IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), null),
                    emptyList(),
                    setOf(SourceKind.VCS),
                    ResetCode("c0ffee"),
                ),
            )

        @JvmStatic
        fun answersOfTheBegin(): List<RunBegin> = listOf(runOfThisTest) + answersThatStartNoRun()

        @JvmStatic
        fun indexWindows(): List<IndexWindow> =
            listOf(
                IndexWindow.AllHistory,
                IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), null),
                IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), Instant.parse("2025-01-01T00:00:00Z")),
            )
    }
}
