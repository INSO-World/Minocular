package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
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
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import at.ac.inso.busy.binocular.core.vcs.domain.Tag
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
class StartIndexingRunUseCaseTest {
    private val startedAt = Instant.parse("2026-12-04T10:00:00.123Z")

    // The Clock reads below the millisecond; `core` truncates every point in time to milliseconds (`core/README.md`, rule 6).
    private val fixture = StartIndexingRunUseCaseFixture(clockStart = Instant.parse("2026-12-04T10:00:00.123456Z"))

    @Test
    fun `a start returns before any Source reads`() =
        fixture.runTest {
            givenEachSourceHoldsOneItem()

            useCase.start(projectId, allKinds, RunMode.FULL, null, null)

            assertEquals(listOf("begin"), calls)
        }

    @ParameterizedTest(name = "answer {0}")
    @MethodSource("answersOfTheBegin")
    fun `a start returns the answer of the begin`(answer: RunBegin) =
        fixture.runTest {
            givenEachSourceHoldsOneItem()
            registry.answer = answer

            val start = useCase.start(projectId, allKinds, RunMode.FULL, null, null)

            assertEquals(answer, start)
        }

    @ParameterizedTest(name = "answer {0}")
    @MethodSource("answersThatStartNoRun")
    fun `a begin that starts no Indexing Run reads no Source`(answer: RunBegin) =
        fixture.runTest {
            givenEachSourceHoldsOneItem()
            registry.answer = answer

            startAndRun()

            assertEquals(emptyList(), reads())
        }

    @Test
    fun `the begin receives the request and a Run lease that ends 2 min after the start`() =
        fixture.runTest {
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
        fixture.runTest {
            givenEachSourceHoldsOneItem()

            startAndRun(window = null)

            assertNull(registry.begins.single().window)
        }

    @Test
    fun `a start for a Project that the ProjectCatalog does not hold returns UnknownProject with the id of the Project`() =
        fixture.runTest {
            val start = useCase.start(ProjectId("Q"), allKinds, RunMode.FULL, null, null)

            assertEquals(RunStart.UnknownProject(ProjectId("Q")), start)
        }

    @Test
    fun `a start for a Project that the ProjectCatalog does not hold begins no Indexing Run`() =
        fixture.runTest {
            useCase.start(ProjectId("Q"), allKinds, RunMode.FULL, null, null)

            assertEquals(emptyList(), registry.begins)
        }

    @Test
    fun `an Indexing Run starts the Sources in the order VCS, ITS, CI, and within a Source kind in the order of the Source ids`() =
        fixture.runTest {
            // The configuration lists the Sources in another order than the start order.
            givenProject(webIssues, backendGit, pipelines, appIssues)
            givenEachSourceHoldsOneItem()

            startAndRun()

            assertEquals(listOf("walk backend-git main", "read app-issues", "read web-issues", "read pipelines"), reads())
        }

    @Test
    fun `the Sources read in parallel, so a Source that starts later reads before an earlier Source ends`() =
        fixture.runTest {
            givenProject(backendGit, webIssues)
            givenMainWalks(listOf(commitB, commitA))
            givenWebIssuesHolds("#1", "#2")

            startAndRun()

            // On the single thread of the StandardTestDispatcher, the Sources take turns after each stored batch. The last batch of
            // backend-git holds the Checkpoint of main.
            val sourcesOfTheAppends = listOf(backendGit.id, webIssues.id, backendGit.id, webIssues.id, backendGit.id)
            assertEquals(sourcesOfTheAppends, factLog.appended.map { it.sourceId() })
        }

    @Test
    fun `an Indexing Run reads no Source of a Source kind that the start does not select`() =
        fixture.runTest {
            givenProject(backendGit, appIssues, webIssues, pipelines)
            givenEachSourceHoldsOneItem()

            startAndRun(SelectedSourceKinds(setOf(SourceKind.CI, SourceKind.VCS)))

            assertEquals(listOf("walk backend-git main", "read pipelines"), reads())
        }

    @Test
    fun `an Indexing Run stores each batch of a Source with its Checkpoint, under its Project and its Indexing Run`() =
        fixture.runTest {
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
        fixture.runTest {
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
        fixture.runTest {
            givenProject(backendGit)
            val v1 = Tag.Key(backendGit.id, "v1")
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
        fixture.runTest {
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
    @MethodSource("at.ac.inso.busy.binocular.core.indexing.application.usecase.StartIndexingRunUseCaseFixture#indexWindows")
    fun `every read covers the Index window that the begin answers`(window: IndexWindow) =
        fixture.runTest {
            givenProject(backendGit, appIssues, webIssues, pipelines)
            // ADR 0005: the store sets the Index window of the Indexing Run in the begin, also the stored one for a start without one.
            registry.answer = RunStart.Started(runId, window)
            givenEachSourceHoldsOneItem()

            startAndRun()

            assertEquals(List(4) { window }, vcs.windows + its.windows + ci.windows)
        }

    @Test
    fun `an Indexing Run closes each sequence of batches that it read to the end`() =
        fixture.runTest {
            givenProject(backendGit, appIssues, webIssues, pipelines)
            givenEachSourceHoldsOneItem()

            startAndRun()

            assertEquals(List(4) { true }, (vcs.walks.values + its.sequences.values + ci.sequences.values).map { it.closed })
        }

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
    }
}
