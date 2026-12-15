package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.CiCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.ItsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildProgress
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildState
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.ResetCode
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunLease
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.SourceKindProgress
import at.ac.inso.busy.binocular.core.indexing.domain.SourceOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.SourceSummary
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.project.application.port.outbound.ProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Provider
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.recording.domain.ProviderStatementId
import at.ac.inso.busy.binocular.core.recording.domain.ReportedOrObserved
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import at.ac.inso.busy.binocular.core.recording.domain.Value
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import at.ac.inso.busy.binocular.core.vcs.domain.Tag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.time.Duration
import java.time.Instant
import java.util.concurrent.Executor
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `StartIndexingRunUseCase` from the begin to the end of an Indexing Run: the sequence diagram of `indexing-run.md`, and
 * `indexing.md`, section "Reading the Sources". Each test runs the run on a `StandardTestDispatcher` (`core/README.md`, rule 9).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StartIndexingRunUseCaseTest {
    private val calls = concurrentList<String>()

    // The Clock reads below the millisecond; `core` truncates every point in time to milliseconds (`core/README.md`, rule 6).
    private val clock = MutableClock(Instant.parse("2026-12-04T10:00:00.123456Z"))
    private val startedAt = Instant.parse("2026-12-04T10:00:00.123Z")

    private val registry = FakeRunRegistry(calls, clock)
    private val factLog = FakeFactLog(calls) { !registry.interrupted }
    private val vcs = FakeVcsSource(calls)
    private val its = FakeItsSource(calls)
    private val ci = FakeCiSource(calls)

    private val projectId = ProjectId("P")
    private val runId = IndexingRunId("R7")
    private val allKinds = SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI))

    private val webIssues = source("web-issues", SourceKind.ITS, ProviderInstance(Provider.GITHUB, "github.com"))
    private val backendGit = source("backend-git", SourceKind.VCS, ProviderInstance.GIT)
    private val pipelines = source("pipelines", SourceKind.CI, ProviderInstance(Provider.GITLAB, "gitlab.com"))
    private val appIssues = source("app-issues", SourceKind.ITS, ProviderInstance(Provider.GITHUB, "github.com"))

    // The Project configuration lists the Sources in this order. The start order is backend-git, app-issues, web-issues and pipelines
    // (`indexing.md`, section "Reading the Sources", rule 1).
    private var project = Project(projectId, listOf(webIssues, backendGit, pipelines, appIssues))

    private val main = Branch.Key(backendGit.id, "main")
    private val v1 = Tag.Key(backendGit.id, "v1")
    private val commitA = Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")
    private val commitB = Commit.Key("9fceb02d0ae598e95dc970b74767f19372d61af8")
    private val commitC = Commit.Key("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391")

    private fun source(
        id: String,
        kind: SourceKind,
        instance: ProviderInstance,
    ) = Source(SourceId(id), projectId, kind, instance, "https://example.org/$id")

    private fun fact(
        source: Source,
        entity: EntityKey,
    ) = Fact(
        SourceRef(source.projectId, source.id),
        entity,
        CanonicalAttribute("title"),
        Value.Text("x"),
        Instant.parse("2026-11-03T09:12:00Z"),
        ReportedOrObserved.Reported(ProviderStatementId("1")),
        runId,
    )

    private fun vcsBatch(commits: List<Commit.Key>) = VcsBatch(commits.map { fact(backendGit, it) }, emptyList(), emptyList())

    private fun itemBatch(
        source: Source,
        kind: EntityKind,
        vararg items: String,
        reachedUpTo: Instant = Instant.parse("2026-11-20T10:00:00Z"),
        providerTotal: Long? = null,
    ) = ItemBatch(items.map { fact(source, TestKey(kind, it)) }, reachedUpTo, providerTotal)

    private fun givenOneRef() {
        vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, commitB)))
    }

    /** Each Source of the Project answers one batch with one item. */
    private fun givenEachSourceHoldsOneItem() {
        givenOneRef()
        vcs.walks[main] = batches(vcsBatch(listOf(commitB)))
        its.sequences[webIssues.id] = batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"))
        its.sequences[appIssues.id] = batches(itemBatch(appIssues, EntityKind.ISSUE, "#2"))
        ci.sequences[pipelines.id] = batches(itemBatch(pipelines, EntityKind.PIPELINE_RUN, "101"))
    }

    private fun TestScope.useCase(executor: Executor = StandardTestDispatcher(testScheduler).asExecutor()): StartIndexingRunUseCase {
        val catalog =
            object : ProjectCatalog {
                override fun projects() = listOf(project)
            }
        return StartIndexingRunUseCase(catalog, registry, factLog, vcs, its, ci, clock, executor)
    }

    private fun TestScope.start(
        kinds: SelectedSourceKinds = allKinds,
        window: IndexWindow? = null,
    ): RunStart = useCase().start(projectId, kinds, RunMode.FULL, window, null)

    private val reads get() = calls.filter { it.startsWith("read ") || it.startsWith("walk ") }

    /** The run snapshot that the call at the index of [calls] wrote, when that call is "snapshot". */
    private fun snapshotOfCall(index: Int): RunSnapshot {
        assertEquals("snapshot", calls[index])
        return registry.snapshots[calls.take(index + 1).count { it == "snapshot" } - 1]
    }

    private fun RunSnapshot.kind(kind: SourceKind): SourceKindProgress = kinds.single { it.kind == kind }

    @Test
    fun `start returns the answer of the begin before the run reads, and the run reads on the Executor`() =
        runTest {
            givenEachSourceHoldsOneItem()

            assertEquals(RunStart.Started(runId, IndexWindow.AllHistory), start())
            assertEquals(listOf("begin"), calls)

            advanceUntilIdle()
            assertEquals(4, factLog.appended.count { it.facts.isNotEmpty() })
            assertEquals("finish", calls.last())
        }

    @Test
    fun `a begin that starts no run returns its answer and reads nothing`() =
        runTest {
            val answers =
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
            answers.forEach { answer ->
                calls.clear()
                registry.answer = answer
                assertEquals(answer, start())
                advanceUntilIdle()
                assertEquals(listOf("begin"), calls)
            }
        }

    @Test
    fun `the begin receives the request and a Run lease that ends 2 min after the start`() =
        runTest {
            val window = IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), null)
            registry.answer = RunStart.AlreadyActive(ActiveWork.Run(IndexingRunId("R6")))

            useCase().start(projectId, allKinds, RunMode.INCREMENTAL, window, ResetCode("c0ffee"))

            val lease = RunLease(startedAt, Instant.parse("2026-12-04T10:02:00.123Z"))
            val expected = FakeRunRegistry.Begin(projectId, allKinds, RunMode.INCREMENTAL, window, ResetCode("c0ffee"), lease)
            assertEquals(listOf(expected), registry.begins)
        }

    @Test
    fun `a Project that the ProjectCatalog does not hold returns UnknownProject with the id of the Project and begins no run`() =
        runTest {
            val unknown = ProjectId("Q")

            assertEquals(RunStart.UnknownProject(unknown), useCase().start(unknown, allKinds, RunMode.FULL, null, null))
            advanceUntilIdle()

            assertEquals(emptyList(), calls)
        }

    @Test
    fun `the run starts the Sources in the order VCS, ITS, CI, and the Sources of a kind in the order of their Source ids`() =
        runTest {
            givenEachSourceHoldsOneItem()

            start()
            advanceUntilIdle()

            assertEquals(listOf("walk backend-git main", "read app-issues", "read web-issues", "read pipelines"), reads)
        }

    @Test
    fun `the Sources read in parallel, so a Source that starts later reads before an earlier Source ends`() =
        runTest {
            // On the single thread of the StandardTestDispatcher, the Sources take turns after each stored batch.
            project = Project(projectId, listOf(backendGit, webIssues))
            givenOneRef()
            vcs.walks[main] = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)))
            val its1 = Instant.parse("2026-11-01T08:00:00Z")
            val its2 = Instant.parse("2026-11-02T08:00:00Z")
            its.sequences[webIssues.id] =
                batches(
                    itemBatch(webIssues, EntityKind.ISSUE, "#1", reachedUpTo = its1),
                    itemBatch(webIssues, EntityKind.ISSUE, "#2", reachedUpTo = its2),
                )

            start()
            advanceUntilIdle()

            assertEquals(
                listOf(null, ItsCheckpoint(webIssues.id, its1), null, ItsCheckpoint(webIssues.id, its2), VcsCheckpoint(main, commitB)),
                factLog.appended.map { it.checkpoint },
            )
            assertTrue(
                registry.snapshots.any {
                    it.kind(SourceKind.VCS).state == KindState.READING && it.kind(SourceKind.ITS).state == KindState.READING
                },
            )
        }

    @Test
    fun `the run reads no Source of a Source kind that the user did not select`() =
        runTest {
            givenEachSourceHoldsOneItem()

            start(SelectedSourceKinds(setOf(SourceKind.CI, SourceKind.VCS)))
            advanceUntilIdle()

            assertEquals(listOf("walk backend-git main", "read pipelines"), reads)
            assertEquals(
                listOf(SourceKind.VCS, SourceKind.CI),
                registry.snapshots
                    .last()
                    .kinds
                    .map { it.kind }
            )
        }

    @Test
    fun `the run stores each batch and then updates the run snapshot`() =
        runTest {
            project = Project(projectId, listOf(webIssues))
            val first = itemBatch(webIssues, EntityKind.ISSUE, "#1", "#2")
            val second = itemBatch(webIssues, EntityKind.ISSUE, "#3")
            its.sequences[webIssues.id] = batches(first, second)

            start()
            advanceUntilIdle()

            assertEquals(listOf(first.facts, second.facts), factLog.appended.map { it.facts })
            assertEquals(listOf(projectId, projectId), factLog.appended.map { it.projectId })
            assertEquals(listOf(runId, runId), factLog.runIds)
            val appends = calls.indices.filter { calls[it] == "append" }
            assertEquals(listOf(2L, 3L), appends.map { snapshotOfCall(it + 1).kind(SourceKind.ITS).itemsRead })
        }

    @Test
    fun `a stored VCS batch holds the Facts, the Commit stubs and the Blobs of the batch of the Walk`() =
        runTest {
            project = Project(projectId, listOf(backendGit))
            givenOneRef()
            val blob = Blob(projectId, Blob.Key("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391"), "fun main() {}".toByteArray())
            val batch = VcsBatch(listOf(fact(backendGit, commitB)), listOf(CommitStub(commitA, emptyList())), listOf(blob))
            vcs.walks[main] = batches(batch)

            start()
            advanceUntilIdle()

            val stored = factLog.appended.first()
            assertEquals(batch.facts, stored.facts)
            assertEquals(batch.commitStubs, stored.commitStubs)
            assertEquals(batch.blobs, stored.blobs)
            assertEquals(
                2L,
                registry.snapshots
                    .last()
                    .kind(SourceKind.VCS)
                    .itemsRead
            )
        }

    @Test
    fun `a Call outcome after batch 1 of 3 ends the run as Failed with a warning and keeps the Checkpoint of the Ref`() =
        runTest {
            // `indexing.md`, invariant 6, and section "Reaction to a Call outcome". Until `core` reacts to each Call outcome as that
            // section states, every Call outcome ends the run as Failed. A Call outcome is no exception (ADR 0007, row 2), so runTest
            // ends without an exception.
            project = Project(projectId, listOf(backendGit))
            givenOneRef()
            val walk =
                FakeBatches(
                    listOf(
                        { CallResult.Success(vcsBatch(listOf(commitB))) },
                        { CallResult.Failure(CallOutcome.Unavailable) },
                        { CallResult.Success(vcsBatch(listOf(commitA))) },
                    ),
                )
            vcs.walks[main] = walk

            start(SelectedSourceKinds(setOf(SourceKind.VCS)))
            advanceUntilIdle()

            assertEquals(listOf(listOf(fact(backendGit, commitB))), factLog.appended.map { it.facts })
            assertEquals(listOf(null), factLog.appended.map { it.checkpoint })
            val reason = "Source backend-git answered with the Call outcome Unavailable, which ends the Indexing Run"
            assertEquals(listOf("snapshot", "finish"), calls.takeLast(2))
            assertEquals(listOf(reason), registry.snapshots.last().warnings)
            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals(reason, summary.failureReason)
            assertEquals(
                listOf(SourceSummary(backendGit.id, null, 1, mapOf(EntityKind.COMMIT to 1L), SourceOutcome.CHANGES, emptyList())),
                summary.sources,
            )
            assertEquals(setOf(SourceKind.VCS), summary.kindsNotRead)
            assertEquals(2, walk.stepsTaken)
            assertTrue(walk.closed)
        }

    @Test
    fun `a Call outcome of one Source stops each other Source at its next boundary between two batches`() =
        runTest {
            // `indexing.md`, section "Reaction to a Call outcome", the example: web-issues answers Unauthorized while backend-git walks
            // main. On the single thread of the StandardTestDispatcher, backend-git stores batch 1 and then waits for its turn.
            project = Project(projectId, listOf(backendGit, webIssues))
            givenOneRef()
            val walk = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)), vcsBatch(listOf(commitC)))
            vcs.walks[main] = walk
            val issues = FakeBatches<ItemBatch>(listOf({ CallResult.Failure(CallOutcome.Unauthorized) }))
            its.sequences[webIssues.id] = issues

            start(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS)))
            advanceUntilIdle()

            assertEquals(listOf(listOf(fact(backendGit, commitB))), factLog.appended.map { it.facts })
            val reason = "Source web-issues answered with the Call outcome Unauthorized, which ends the Indexing Run"
            val warningUpdate = calls.indices.first { calls[it] == "snapshot" && reason in snapshotOfCall(it).warnings }
            assertTrue(warningUpdate < calls.indexOf("finish"))
            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals(reason, summary.failureReason)
            val noItem = listOf("Source web-issues: the Indexing Run examined no item")
            assertEquals(
                listOf(
                    SourceSummary(backendGit.id, null, 1, mapOf(EntityKind.COMMIT to 1L), SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(webIssues.id, null, 0, emptyMap(), SourceOutcome.NOTHING_EXAMINED, noItem),
                ),
                summary.sources,
            )
            assertEquals(setOf(SourceKind.VCS, SourceKind.ITS), summary.kindsNotRead)
            assertEquals(1, walk.stepsTaken)
            assertTrue(walk.closed)
            assertTrue(issues.closed)
        }

    @Test
    fun `an exception of a port ends the run as Failed with the reason, and core throws the exception again`() {
        // ADR 0007, row 3. The exception ends in the uncaught-exception handler (ADR 0007, amendment of 2026-11-30), so runTest throws
        // the exception at its end.
        val walk = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)), vcsBatch(listOf(commitC)))
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(backendGit))
                    givenOneRef()
                    vcs.walks[main] = walk
                    factLog.onAppend = { if (factLog.appended.size == 1) throw IllegalStateException("disk full") }

                    start(SelectedSourceKinds(setOf(SourceKind.VCS)))
                    advanceUntilIdle()

                    assertEquals(1, factLog.appended.size)
                    val summary = registry.summaries.single()
                    assertEquals(RunEnd.FAILED, summary.end)
                    assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
                    assertEquals(SourceKind.VCS, summary.kindsNotRead.single())
                }
            }
        assertEquals("disk full", error.message)
        assertEquals(2, walk.stepsTaken)
        assertTrue(walk.closed)
    }

    @Test
    fun `when the finish of a failed run fails as well, core throws the first exception`() {
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(backendGit))
                    givenOneRef()
                    vcs.walks[main] = batches(vcsBatch(listOf(commitB)))
                    factLog.onAppend = { throw IllegalStateException("disk full") }
                    registry.finishFailure = IllegalStateException("connection lost")

                    start(SelectedSourceKinds(setOf(SourceKind.VCS)))
                    advanceUntilIdle()

                    assertEquals("finish", calls.last())
                    assertEquals(emptyList(), registry.summaries)
                }
            }
        assertEquals("disk full", error.message)
        assertTrue(error.suppressedOfChain().any { it.message == "connection lost" }, error.stackTraceToString())
    }

    @Test
    fun `a cancelled coroutine of the run stops the read and finishes nothing`() =
        runTest {
            // ADR 0007, amendment of 2026-12-09: the next begin of the Project marks the run Interrupted once its Run lease expires.
            // The coroutine of the run is cancelled while web-issues appends batch 2 of 3.
            project = Project(projectId, listOf(webIssues))
            val sequence =
                batches(
                    itemBatch(webIssues, EntityKind.ISSUE, "#1"),
                    itemBatch(webIssues, EntityKind.ISSUE, "#2"),
                    itemBatch(webIssues, EntityKind.ISSUE, "#3"),
                )
            its.sequences[webIssues.id] = sequence
            val dispatcher = JobRecordingDispatcher(StandardTestDispatcher(testScheduler))
            factLog.onAppend = { if (factLog.appended.size == 1) dispatcher.runJob().cancel() }

            useCase(dispatcher.asExecutor()).start(projectId, SelectedSourceKinds(setOf(SourceKind.ITS)), RunMode.FULL, null, null)
            advanceUntilIdle()

            assertEquals(2, factLog.appended.size)
            assertEquals(2, sequence.stepsTaken)
            assertTrue(sequence.closed)
            assertTrue("finish" !in calls)
            assertEquals(emptyList(), registry.summaries)
        }

    @Test
    fun `a CancellationException that a port throws while the coroutine of the run is active ends the run as Failed`() =
        runTest {
            // ADR 0007, row 3, and amendment of 2026-12-09: only a cancelled coroutine of the run finishes nothing. The first update
            // of the run snapshot runs in the coroutine of the run, before any Source reads.
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] = batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"))
            registry.onUpdate = { if (registry.snapshots.isEmpty()) throw CancellationException("the store closed") }

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals("java.util.concurrent.CancellationException: the store closed", summary.failureReason)
            assertEquals(emptyList(), factLog.appended)
        }

    @Test
    fun `a CancellationException that a port throws while a Source reads ends the run as Failed and stops each other Source`() =
        runTest {
            project = Project(projectId, listOf(backendGit, webIssues))
            givenOneRef()
            val walk = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)), vcsBatch(listOf(commitC)))
            vcs.walks[main] = walk
            val issues =
                batches(
                    itemBatch(webIssues, EntityKind.ISSUE, "#1"),
                    itemBatch(webIssues, EntityKind.ISSUE, "#2"),
                    itemBatch(webIssues, EntityKind.ISSUE, "#3"),
                )
            its.sequences[webIssues.id] = issues
            factLog.onAppend = {
                if (it.sourceId() == webIssues.id && factLog.appends(webIssues.id) == 1) throw CancellationException("the store closed")
            }

            start(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS)))
            advanceUntilIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals("java.util.concurrent.CancellationException: the store closed", summary.failureReason)
            assertEquals(setOf(SourceKind.VCS, SourceKind.ITS), summary.kindsNotRead)
            assertEquals(mapOf(backendGit.id to 2, webIssues.id to 1), factLog.appendCounts())
            assertEquals(2, walk.stepsTaken)
            assertTrue(walk.closed)
            assertTrue(issues.closed)
        }

    @Test
    fun `a run that fails stops no later run of the same use case`() {
        // `app` builds one `StartIndexingRunUseCase` for every Project, and all runs share its coroutine scope. The exception of
        // run R7 must not cancel that scope, or every later run would begin and never read. runTest throws the exception of R7 at its end.
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(backendGit))
                    givenOneRef()
                    val vcsOnly = SelectedSourceKinds(setOf(SourceKind.VCS))
                    val useCase = useCase()

                    vcs.walks[main] = FakeBatches<VcsBatch>(listOf({ throw IllegalStateException("the Walk of main broke") }))
                    useCase.start(projectId, vcsOnly, RunMode.FULL, null, null)
                    advanceUntilIdle()

                    val r8 = IndexingRunId("R8")
                    registry.runId = r8
                    vcs.walks[main] = batches(vcsBatch(listOf(commitB)))
                    useCase.start(projectId, vcsOnly, RunMode.FULL, null, null)
                    advanceUntilIdle()

                    assertEquals(listOf(r8, r8), factLog.runIds)
                    assertEquals(listOf(runId to RunEnd.FAILED, r8 to RunEnd.COMPLETED), registry.summaries.map { it.runId to it.end })
                }
            }
        assertEquals("the Walk of main broke", error.message)
    }

    @Test
    fun `a complete Walk appends the Checkpoint of its Ref after its last batch, and no batch of the Walk carries a Checkpoint`() =
        runTest {
            project = Project(projectId, listOf(backendGit))
            vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, commitB), RefHead(v1, commitC)))
            vcs.walks[main] = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)))
            vcs.walks[v1] = batches(vcsBatch(listOf(commitC)))

            start()
            advanceUntilIdle()

            assertEquals(
                listOf(null, null, VcsCheckpoint(main, commitB), null, VcsCheckpoint(v1, commitC)),
                factLog.appended.map { it.checkpoint },
            )
            assertEquals(emptyList(), factLog.appended[2].facts)
            assertEquals(listOf("walk backend-git main", "walk backend-git v1"), reads)
        }

    @Test
    fun `each batch of an ITS Source and of a CI Source carries the Checkpoint of the point in time that the batch reached`() =
        runTest {
            project = Project(projectId, listOf(webIssues, pipelines))
            val its1 = Instant.parse("2026-11-01T08:00:00Z")
            val its2 = Instant.parse("2026-11-02T08:00:00Z")
            val ci1 = Instant.parse("2026-11-03T08:00:00Z")
            its.sequences[webIssues.id] =
                batches(
                    itemBatch(webIssues, EntityKind.ISSUE, "#1", reachedUpTo = its1),
                    itemBatch(webIssues, EntityKind.ISSUE, "#2", reachedUpTo = its2),
                )
            ci.sequences[pipelines.id] = batches(itemBatch(pipelines, EntityKind.PIPELINE_RUN, "101", reachedUpTo = ci1))

            start()
            advanceUntilIdle()

            // The two Sources read in parallel and take turns after each batch.
            assertEquals(
                listOf(ItsCheckpoint(webIssues.id, its1), CiCheckpoint(pipelines.id, ci1), ItsCheckpoint(webIssues.id, its2)),
                factLog.appended.map { it.checkpoint },
            )
        }

    @Test
    fun `a start without an Index window reads the stored Index window of the Project, which the begin answers`() =
        runTest {
            // ADR 0005: "No window flag means the stored window". The store knows the stored Index window and answers it in the begin.
            val stored = IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), null)
            registry.storedWindow = stored
            givenEachSourceHoldsOneItem()

            start(window = null)
            advanceUntilIdle()

            assertNull(registry.begins.single().window)
            assertEquals(List(4) { stored }, (its.reads + vcs.reads + ci.reads).map { it.window })
            assertEquals(
                List(4) { stored },
                registry.summaries
                    .single()
                    .sources
                    .map { it.rangeExamined }
            )
        }

    @Test
    fun `a start without an Index window of a Project without data reads all history`() =
        runTest {
            givenEachSourceHoldsOneItem()

            start(window = null)
            advanceUntilIdle()

            assertEquals(List(4) { IndexWindow.AllHistory }, (its.reads + vcs.reads + ci.reads).map { it.window })
        }

    @Test
    fun `every read covers the Index window that the start names`() =
        runTest {
            val window = IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), Instant.parse("2025-01-01T00:00:00Z"))
            givenEachSourceHoldsOneItem()

            start(window = window)
            advanceUntilIdle()

            assertEquals(window, registry.begins.single().window)
            assertEquals(setOf(window), (its.reads + vcs.reads + ci.reads).map { it.window }.toSet())
            assertEquals(
                setOf(window),
                registry.summaries
                    .single()
                    .sources
                    .map { it.rangeExamined }
                    .toSet()
            )
        }

    @Test
    fun `a run that examines no item records a warning in the run snapshot and in the Run summary`() =
        runTest {
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] = batches()

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            val warning = "Source web-issues: the Indexing Run examined no item"
            assertEquals(listOf(warning), registry.snapshots.last().warnings)
            val summary =
                registry.summaries
                    .single()
                    .sources
                    .single()
            assertEquals(SourceOutcome.NOTHING_EXAMINED, summary.outcome)
            assertEquals(listOf(warning), summary.warnings)
        }

    @Test
    fun `a VCS Source without a Ref records a warning`() =
        runTest {
            project = Project(projectId, listOf(backendGit))
            vcs.refs[backendGit.id] = CallResult.Success(emptyList())

            start(SelectedSourceKinds(setOf(SourceKind.VCS)))
            advanceUntilIdle()

            assertEquals(listOf("Source backend-git: the Indexing Run examined no item"), registry.snapshots.last().warnings)
            assertEquals(emptyList(), factLog.appended)
        }

    @Test
    fun `a selected Source kind without a Source of the Project records a warning and is named in the Run summary as not read`() =
        runTest {
            project = Project(projectId, listOf(backendGit))
            givenOneRef()
            vcs.walks[main] = batches(vcsBatch(listOf(commitB)))

            start(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.CI)))
            advanceUntilIdle()

            val warning = "Project P holds no Source of the Source kind CI"
            assertEquals(listOf(warning), registry.snapshots.first().warnings)
            assertEquals(listOf(warning), registry.snapshots.last().warnings)
            assertEquals(
                KindState.WAITING,
                registry.snapshots
                    .last()
                    .kind(SourceKind.CI)
                    .state
            )
            assertEquals(setOf(SourceKind.CI), registry.summaries.single().kindsNotRead)
            assertEquals(listOf("walk backend-git main"), reads)
        }

    @Test
    fun `the run ends with a Run summary of each Source in the start order`() =
        runTest {
            givenOneRef()
            vcs.walks[main] = batches(vcsBatch(listOf(commitB, commitA)))
            its.sequences[webIssues.id] =
                batches(
                    ItemBatch(
                        listOf(fact(webIssues, TestKey(EntityKind.ISSUE, "#1")), fact(webIssues, TestKey(EntityKind.NOTE, "n1"))),
                        Instant.parse("2026-11-20T10:00:00Z"),
                        null,
                    ),
                )
            its.sequences[appIssues.id] = batches(ItemBatch(emptyList(), Instant.parse("2026-11-20T10:00:00Z"), null))
            ci.sequences[pipelines.id] = batches(itemBatch(pipelines, EntityKind.PIPELINE_RUN, "101", "102"))

            start()
            advanceUntilIdle()

            val summary = registry.summaries.single()
            assertEquals(runId, summary.runId)
            assertEquals(RunEnd.COMPLETED, summary.end)
            assertNull(summary.failureReason)
            assertEquals(emptySet(), summary.kindsNotRead)
            val all = IndexWindow.AllHistory
            val webFacts = mapOf(EntityKind.ISSUE to 1L, EntityKind.NOTE to 1L)
            val noItem = listOf("Source app-issues: the Indexing Run examined no item")
            assertEquals(
                listOf(
                    SourceSummary(backendGit.id, all, 2, mapOf(EntityKind.COMMIT to 2L), SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(appIssues.id, all, 0, emptyMap(), SourceOutcome.NOTHING_EXAMINED, noItem),
                    SourceSummary(webIssues.id, all, 1, webFacts, SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(pipelines.id, all, 2, mapOf(EntityKind.PIPELINE_RUN to 2L), SourceOutcome.CHANGES, emptyList()),
                ),
                summary.sources,
            )
            assertEquals("finish", calls.last())
        }

    @Test
    fun `the run snapshot shows each Source kind waiting, then reading, then done as of the start of the run`() =
        runTest {
            givenEachSourceHoldsOneItem()

            start()
            advanceUntilIdle()

            val first = registry.snapshots.first()
            assertEquals(ActiveWork.Run(runId), first.work)
            assertEquals(projectId, first.projectId)
            assertEquals(listOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI), first.kinds.map { it.kind })
            assertEquals(setOf(KindState.WAITING), first.kinds.map { it.state }.toSet())

            val firstAppend = calls.indexOf("append")
            val whileReadingVcs = snapshotOfCall(firstAppend + 1)
            assertEquals(SourceKindProgress(SourceKind.VCS, KindState.READING, 1, null, null), whileReadingVcs.kind(SourceKind.VCS))
            assertEquals(KindState.WAITING, whileReadingVcs.kind(SourceKind.ITS).state)

            // The ITS Sources start while the VCS Source still reads.
            val beforeFirstItsRead = snapshotOfCall(calls.indexOf("read app-issues") - 1)
            assertEquals(SourceKindProgress(SourceKind.ITS, KindState.READING, 0, null, null), beforeFirstItsRead.kind(SourceKind.ITS))
            assertEquals(KindState.READING, beforeFirstItsRead.kind(SourceKind.VCS).state)

            val last = registry.snapshots.last()
            assertEquals(
                listOf(
                    SourceKindProgress(SourceKind.VCS, KindState.DONE, 1, null, startedAt),
                    SourceKindProgress(SourceKind.ITS, KindState.DONE, 2, null, startedAt),
                    SourceKindProgress(SourceKind.CI, KindState.DONE, 1, null, startedAt),
                ),
                last.kinds,
            )
            assertEquals(RebuildProgress(RebuildState.WAITING, 0, null), last.rebuild)
            assertEquals(emptyList(), last.warnings)
        }

    @Test
    fun `a Source kind is done only when its last Source is read`() =
        runTest {
            project = Project(projectId, listOf(webIssues, appIssues))
            its.sequences[appIssues.id] = batches(itemBatch(appIssues, EntityKind.ISSUE, "#1"))
            its.sequences[webIssues.id] =
                batches(itemBatch(webIssues, EntityKind.ISSUE, "#2"), itemBatch(webIssues, EntityKind.ISSUE, "#3"))

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            // app-issues is read after its 1 batch, while web-issues still reads its second batch.
            val firstDone = registry.snapshots.first { it.kind(SourceKind.ITS).state == KindState.DONE }
            assertEquals(3L, firstDone.kind(SourceKind.ITS).itemsRead)
        }

    @Test
    fun `the Provider total of a Source kind is the sum of the latest Provider total of each Source of the kind`() =
        runTest {
            project = Project(projectId, listOf(webIssues, appIssues, pipelines))
            its.sequences[webIssues.id] =
                batches(
                    itemBatch(webIssues, EntityKind.ISSUE, "#1", providerTotal = 10),
                    itemBatch(webIssues, EntityKind.ISSUE, "#2", providerTotal = 12),
                )
            its.sequences[appIssues.id] =
                batches(
                    itemBatch(appIssues, EntityKind.ISSUE, "#1", providerTotal = 5),
                    itemBatch(appIssues, EntityKind.ISSUE, "#2"),
                )
            ci.sequences[pipelines.id] = batches(itemBatch(pipelines, EntityKind.PIPELINE_RUN, "101"))

            start()
            advanceUntilIdle()

            // The Sources start in the order app-issues, web-issues and pipelines, and take turns after each batch.
            val totals = calls.indices.filter { calls[it] == "append" }.map { snapshotOfCall(it + 1).kind(SourceKind.ITS).providerTotal }
            assertEquals(listOf(5L, 15L, 15L, 15L, 17L), totals)
            assertNull(
                registry.snapshots
                    .last()
                    .kind(SourceKind.CI)
                    .providerTotal
            )
        }

    @Test
    fun `the run closes each sequence of batches that it read to the end`() =
        runTest {
            givenEachSourceHoldsOneItem()
            val sequences = listOf(vcs.walks.getValue(main)) + its.sequences.values + ci.sequences.values

            start()
            advanceUntilIdle()

            assertEquals(listOf(true, true, true, true), sequences.map { it.closed })
        }

    private val cancel = CancelIndexingRunUseCase(registry, clock)

    /** Records a Cancellation of R7 and checks that the Cancellation reached the active run. */
    private fun cancelRun() = assertEquals(CancelResult.Cancelling, cancel.cancel(runId))

    @Test
    fun `a Cancellation during batch 1 of 3 of a Walk stops the Walk, keeps the Checkpoint of the Ref and ends the run as Cancelled`() =
        runTest {
            // Invariant 6. The Cancellation is recorded while backend-git appends batch 1, so the update after batch 1 answers that a
            // Cancellation is recorded. A Cancellation is no exception (ADR 0007, row 1), so runTest ends without an exception.
            project = Project(projectId, listOf(backendGit))
            givenOneRef()
            val walk = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)), vcsBatch(listOf(commitC)))
            vcs.walks[main] = walk
            factLog.onAppend = { if (factLog.appended.isEmpty()) cancelRun() }

            start(SelectedSourceKinds(setOf(SourceKind.VCS)))
            advanceUntilIdle()

            assertEquals(listOf(listOf(fact(backendGit, commitB))), factLog.appended.map { it.facts })
            assertEquals(listOf(null), factLog.appended.map { it.checkpoint })
            assertEquals(1, walk.stepsTaken)
            assertTrue(walk.closed)
            assertEquals(listOf("cancel", "append", "snapshot", "snapshot", "finish"), calls.takeLast(5))
            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end)
            assertNull(summary.failureReason)
            assertFalse(summary.rebuildCompleted)
            assertEquals(
                listOf(SourceSummary(backendGit.id, null, 1, mapOf(EntityKind.COMMIT to 1L), SourceOutcome.CHANGES, emptyList())),
                summary.sources,
            )
            assertEquals(setOf(SourceKind.VCS), summary.kindsNotRead)
            assertEquals(emptyList(), registry.snapshots.last().warnings)
        }

    @Test
    fun `a Cancellation stops each other Source at its next boundary, and the batches stored before the Cancellation stay stored`() =
        runTest {
            // On the single thread of the StandardTestDispatcher, backend-git and web-issues take turns after each batch. The
            // Cancellation is recorded while backend-git appends batch 2; web-issues has stored batch 1 and waits for its turn.
            project = Project(projectId, listOf(backendGit, webIssues))
            givenOneRef()
            val walk = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)), vcsBatch(listOf(commitC)))
            vcs.walks[main] = walk
            val issues =
                batches(
                    itemBatch(webIssues, EntityKind.ISSUE, "#1", reachedUpTo = Instant.parse("2026-11-20T10:00:00Z")),
                    itemBatch(webIssues, EntityKind.ISSUE, "#2", reachedUpTo = Instant.parse("2026-11-21T10:00:00Z")),
                )
            its.sequences[webIssues.id] = issues
            factLog.onAppend = { if (it.sourceId() == backendGit.id && factLog.appends(backendGit.id) == 1) cancelRun() }

            start(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS)))
            advanceUntilIdle()

            // `core` deletes nothing: the 2 batches of main and batch 1 of web-issues with its Checkpoint stay stored, and no batch
            // carries a Checkpoint of main.
            assertEquals(
                listOf(
                    listOf(fact(backendGit, commitB)) to null,
                    listOf(fact(webIssues, TestKey(EntityKind.ISSUE, "#1"))) to
                        ItsCheckpoint(webIssues.id, Instant.parse("2026-11-20T10:00:00Z")),
                    listOf(fact(backendGit, commitA)) to null,
                ),
                factLog.appended.map { it.facts to it.checkpoint },
            )
            assertEquals(2, walk.stepsTaken)
            assertEquals(1, issues.stepsTaken)
            assertTrue(walk.closed)
            assertTrue(issues.closed)
            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end)
            assertEquals(
                listOf(
                    SourceSummary(backendGit.id, null, 2, mapOf(EntityKind.COMMIT to 2L), SourceOutcome.CHANGES, emptyList()),
                    SourceSummary(webIssues.id, null, 1, mapOf(EntityKind.ISSUE to 1L), SourceOutcome.CHANGES, emptyList()),
                ),
                summary.sources,
            )
            assertEquals(setOf(SourceKind.VCS, SourceKind.ITS), summary.kindsNotRead)
        }

    @Test
    fun `the last update of a cancelled run shows each Source kind with a Source that is not done as cancelled`() =
        runTest {
            // `indexing.md`, section "Cancellation", step 3. backend-git reads its only batch to the end, and the Cancellation is
            // recorded while web-issues appends batch 2 of 3. The Project holds no CI Source.
            project = Project(projectId, listOf(backendGit, webIssues))
            givenOneRef()
            vcs.walks[main] = batches(vcsBatch(listOf(commitB)))
            its.sequences[webIssues.id] =
                batches(
                    itemBatch(webIssues, EntityKind.ISSUE, "#1"),
                    itemBatch(webIssues, EntityKind.ISSUE, "#2"),
                    itemBatch(webIssues, EntityKind.ISSUE, "#3"),
                )
            factLog.onAppend = { if (it.sourceId() == webIssues.id && factLog.appends(webIssues.id) == 1) cancelRun() }

            start()
            advanceUntilIdle()

            val cancelledAt = calls.lastIndexOf("snapshot")
            assertEquals(listOf("snapshot", "finish"), calls.drop(cancelledAt))
            val last = snapshotOfCall(cancelledAt)
            assertEquals(
                listOf(
                    SourceKindProgress(SourceKind.VCS, KindState.DONE, 1, null, startedAt),
                    SourceKindProgress(SourceKind.ITS, KindState.CANCELLED, 2, null, null),
                    SourceKindProgress(SourceKind.CI, KindState.WAITING, 0, null, null),
                ),
                last.kinds,
            )
            assertEquals(listOf("Project P holds no Source of the Source kind CI"), last.warnings)
            // Before the last update, ITS was reading when the update after batch 2 answered that a Cancellation is recorded.
            assertEquals(KindState.READING, snapshotOfCall(cancelledAt - 1).kind(SourceKind.ITS).state)
            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end)
            assertEquals(IndexWindow.AllHistory, summary.sources.single { it.sourceId == backendGit.id }.rangeExamined)
            assertNull(summary.sources.single { it.sourceId == webIssues.id }.rangeExamined)
            assertEquals(setOf(SourceKind.ITS, SourceKind.CI), summary.kindsNotRead)
        }

    @Test
    fun `a Cancellation recorded before the first update of the run snapshot stops the run before any Source reads`() =
        runTest {
            givenEachSourceHoldsOneItem()

            assertEquals(RunStart.Started(runId, IndexWindow.AllHistory), start())
            cancelRun()
            advanceUntilIdle()

            assertEquals(emptyList(), reads)
            assertEquals(emptyList(), factLog.appended)
            assertEquals(listOf("begin", "cancel", "snapshot", "snapshot", "finish"), calls)
            assertEquals(
                setOf(KindState.CANCELLED),
                registry.snapshots
                    .last()
                    .kinds
                    .map { it.state }
                    .toSet()
            )
            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end)
            assertEquals(emptyList(), summary.sources)
            assertEquals(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI), summary.kindsNotRead)
        }

    @Test
    fun `a Cancellation that the update after the end of the last Source answers ends the run as Cancelled with every Source kind done`() =
        runTest {
            // The Cancellation is recorded while backend-git appends the Checkpoint of main after the complete Walk, so the Checkpoint
            // advances, and the update that marks VCS done answers that a Cancellation is recorded.
            project = Project(projectId, listOf(backendGit))
            givenOneRef()
            vcs.walks[main] = batches(vcsBatch(listOf(commitB)))
            factLog.onAppend = { if (it.checkpoint != null) cancelRun() }

            start(SelectedSourceKinds(setOf(SourceKind.VCS)))
            advanceUntilIdle()

            assertEquals(VcsCheckpoint(main, commitB), factLog.appended.last().checkpoint)
            assertEquals(
                listOf(SourceKindProgress(SourceKind.VCS, KindState.DONE, 1, null, startedAt)),
                registry.snapshots.last().kinds,
            )
            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end)
            assertEquals(IndexWindow.AllHistory, summary.sources.single().rangeExamined)
            assertEquals(emptySet(), summary.kindsNotRead)
        }

    @Test
    fun `a Call outcome that the update with the answer of a Cancellation records ends the run as Failed`() =
        runTest {
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] =
                FakeBatches(
                    listOf(
                        { CallResult.Success(itemBatch(webIssues, EntityKind.ISSUE, "#1")) },
                        { CallResult.Failure(CallOutcome.Unauthorized) },
                    ),
                )
            val reason = "Source web-issues answered with the Call outcome Unauthorized, which ends the Indexing Run"
            registry.onUpdate = { snapshot -> if (reason in snapshot.warnings && !registry.cancellationRecorded) cancelRun() }

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            assertTrue(registry.cancellationRecorded)
            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals(reason, summary.failureReason)
            assertTrue(registry.snapshots.none { snapshot -> snapshot.kinds.any { it.state == KindState.CANCELLED } })
        }

    @Test
    fun `when the last update of a cancelled run answers that the Run lease is lost, the run finishes nothing`() =
        runTest {
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] =
                batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"), itemBatch(webIssues, EntityKind.ISSUE, "#2"))
            factLog.onAppend = { if (factLog.appended.isEmpty()) cancelRun() }
            registry.onUpdate = { snapshot -> if (snapshot.kinds.any { it.state == KindState.CANCELLED }) registry.interrupted = true }

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            assertEquals("snapshot", calls.last())
            assertEquals(emptyList(), registry.summaries)
            assertEquals(1, factLog.appended.size)
        }

    @Test
    fun `when the last update of a cancelled run throws, the run ends as Failed and core throws the exception again`() {
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(webIssues))
                    its.sequences[webIssues.id] =
                        batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"), itemBatch(webIssues, EntityKind.ISSUE, "#2"))
                    factLog.onAppend = { if (factLog.appended.isEmpty()) cancelRun() }
                    registry.onUpdate = { snapshot ->
                        if (snapshot.kinds.any { it.state == KindState.CANCELLED }) throw IllegalStateException("connection lost")
                    }

                    start(SelectedSourceKinds(setOf(SourceKind.ITS)))
                    advanceUntilIdle()

                    val summary = registry.summaries.single()
                    assertEquals(RunEnd.FAILED, summary.end)
                    assertEquals("java.lang.IllegalStateException: connection lost", summary.failureReason)
                }
            }
        assertEquals("connection lost", error.message)
    }

    /**
     * Runs web-issues over [issues], whose close throws, and checks that the run ends as Failed with the exception of the close and
     * that `core` throws the exception again. `core` closes the sequence when a Call outcome or a Cancellation stops the run.
     */
    private fun assertCloseFailsTheStoppedRun(
        issues: FakeBatches<ItemBatch>,
        givenStop: () -> Unit = {},
    ) {
        issues.onClose = { throw IllegalStateException("connection reset") }
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(webIssues))
                    its.sequences[webIssues.id] = issues
                    givenStop()

                    start(SelectedSourceKinds(setOf(SourceKind.ITS)))
                    advanceUntilIdle()

                    val summary = registry.summaries.single()
                    assertEquals(RunEnd.FAILED, summary.end)
                    assertEquals("java.lang.IllegalStateException: connection reset", summary.failureReason)
                    assertEquals(1, factLog.appended.size)
                }
            }
        assertEquals("connection reset", error.message)
    }

    @Test
    fun `when the close of a sequence throws after a Cancellation, the run ends as Failed and core throws the exception again`() =
        assertCloseFailsTheStoppedRun(
            batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"), itemBatch(webIssues, EntityKind.ISSUE, "#2")),
        ) { factLog.onAppend = { if (factLog.appended.isEmpty()) cancelRun() } }

    @Test
    fun `when the close of a sequence throws after a Call outcome, the run ends as Failed and core throws the exception again`() =
        assertCloseFailsTheStoppedRun(
            FakeBatches(
                listOf(
                    { CallResult.Success(itemBatch(webIssues, EntityKind.ISSUE, "#1")) },
                    { CallResult.Failure(CallOutcome.Unauthorized) },
                ),
            ),
        )

    @Test
    fun `when the close of a sequence throws a CancellationException after a Cancellation, the run ends as Failed`() =
        runTest {
            project = Project(projectId, listOf(webIssues))
            val issues = batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"), itemBatch(webIssues, EntityKind.ISSUE, "#2"))
            issues.onClose = { throw CancellationException("the client closed") }
            its.sequences[webIssues.id] = issues
            factLog.onAppend = { if (factLog.appended.isEmpty()) cancelRun() }

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals("java.util.concurrent.CancellationException: the client closed", summary.failureReason)
            assertEquals(1, factLog.appended.size)
        }

    @Test
    fun `a Cancellation that the update at the start of a Source answers stops the run before the Source reads`() =
        runTest {
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] = batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"))
            registry.onUpdate = { snapshot -> if (snapshot.kind(SourceKind.ITS).state == KindState.READING) cancelRun() }

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            assertEquals(emptyList(), reads)
            assertEquals(emptyList(), factLog.appended)
            assertEquals(RunEnd.CANCELLED, registry.summaries.single().end)
        }

    // The Run lease: `CONTEXT.md`, Run lease; ADR 0002, amendment "lost Run lease".

    private fun leaseRenewedAfter(duration: Duration): RunLease =
        RunLease(startedAt.plus(duration), startedAt.plus(duration).plus(Duration.ofMinutes(2)))

    /** A batch of web-issues with one Issue, which the Provider answers once the Clock has moved by the duration. */
    private fun issueAfter(
        duration: Duration,
        item: String,
        whenAnswered: () -> Unit = {},
    ): () -> CallResult<ItemBatch> =
        {
            clock.advance(duration)
            whenAnswered()
            CallResult.Success(itemBatch(webIssues, EntityKind.ISSUE, item))
        }

    @Test
    fun `the run renews its Run lease once 30 s have passed since the last renewal, each time until 2 min after the renewal`() =
        runTest {
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] =
                FakeBatches(
                    listOf(
                        issueAfter(Duration.ofSeconds(20), "#1"),
                        issueAfter(Duration.ofSeconds(10), "#2"),
                        issueAfter(Duration.ofMillis(29_999), "#3"),
                        issueAfter(Duration.ofMillis(1), "#4"),
                    ),
                )

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            // The updates: ITS waiting at 0 s, ITS reading at 0 s, the batches at 20 s, 30 s, 59.999 s and 60 s, and ITS done at 60 s.
            val first = leaseRenewedAfter(Duration.ZERO)
            val second = leaseRenewedAfter(Duration.ofSeconds(30))
            val third = leaseRenewedAfter(Duration.ofSeconds(60))
            assertEquals(first, registry.begins.single().lease)
            assertEquals(listOf(first, first, first, second, second, third, third), registry.leases)
        }

    @Test
    fun `a batch of 90 s after an update without a renewal keeps the Run lease, so no later begin takes the Project`() =
        runTest {
            // `CONTEXT.md`, Run lease: the update after batch 1, at 29.999 s, does not renew the Run lease that ends at 120 s. Batch 2
            // takes 90 s and ends at 119.999 s, 1 ms before the Run lease ends. The test below with a batch of 90.001 s is the other
            // side of the bound.
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] =
                FakeBatches(
                    listOf(
                        issueAfter(Duration.ofMillis(29_999), "#1"),
                        issueAfter(Duration.ofSeconds(90), "#2") { assertFalse(registry.laterBegin()) },
                    ),
                )

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            assertFalse(registry.interrupted)
            assertEquals(RunEnd.COMPLETED, registry.summaries.single().end)
            assertEquals(2, factLog.appended.size)
            assertEquals(leaseRenewedAfter(Duration.ofMillis(119_999)), registry.leases.last())
        }

    @Test
    fun `a Run lease that expired without a later begin is renewed at the next update, and the run goes on`() =
        runTest {
            // ADR 0002, amendment "lost Run lease": only a later begin takes the Project from a run whose Run lease has expired.
            project = Project(projectId, listOf(webIssues))
            its.sequences[webIssues.id] =
                FakeBatches(listOf(issueAfter(Duration.ofMinutes(3), "#1"), issueAfter(Duration.ofSeconds(1), "#2")))

            start(SelectedSourceKinds(setOf(SourceKind.ITS)))
            advanceUntilIdle()

            assertEquals(leaseRenewedAfter(Duration.ofMinutes(3)), registry.leases.last())
            assertEquals(RunEnd.COMPLETED, registry.summaries.single().end)
            assertEquals(2, factLog.appended.size)
        }

    @Test
    fun `when an update answers that the Run lease is lost, the run stops at once, appends nothing more and finishes nothing`() =
        runTest {
            // The Run lease of R7 expires while backend-git stores batch 1, and a later begin of another Indexing Run marks R7
            // Interrupted before the update of the run snapshot that follows the append. web-issues has not started yet.
            project = Project(projectId, listOf(backendGit, webIssues))
            givenOneRef()
            val walk = batches(vcsBatch(listOf(commitB)), vcsBatch(listOf(commitA)))
            vcs.walks[main] = walk
            its.sequences[webIssues.id] = batches(itemBatch(webIssues, EntityKind.ISSUE, "#1"))
            registry.onUpdate = {
                if (factLog.appended.size == 1 && !registry.interrupted) {
                    clock.advance(Duration.ofMinutes(3))
                    assertTrue(registry.laterBegin())
                }
            }

            start(SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS)))
            advanceUntilIdle()

            assertEquals(listOf(listOf(fact(backendGit, commitB))), factLog.appended.map { it.facts })
            assertEquals(listOf("walk backend-git main"), reads)
            assertTrue("finish" !in calls, calls.toString())
            assertEquals(1, walk.stepsTaken)
            assertTrue(walk.closed)
        }

    @Test
    fun `when a later begin takes the Project while a Source reads a batch, the store rejects the append and core throws the rejection`() {
        // ADR 0002, amendment "lost Run lease", the example: batch 2 of web-issues takes 3 min, so the Run lease of R7 expires, and a
        // later begin marks R7 Interrupted. FactLog throws at the append, and RunRegistry throws at the finish.
        val issues =
            FakeBatches(
                listOf(
                    issueAfter(Duration.ofSeconds(1), "#1"),
                    issueAfter(Duration.ofMinutes(3), "#2") { assertTrue(registry.laterBegin()) },
                    issueAfter(Duration.ofSeconds(1), "#3"),
                ),
            )
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(webIssues))
                    its.sequences[webIssues.id] = issues

                    start(SelectedSourceKinds(setOf(SourceKind.ITS)))
                    advanceUntilIdle()

                    assertEquals(1, factLog.appended.size)
                    assertEquals("finish", calls.last())
                    assertEquals(emptyList(), registry.summaries)
                }
            }
        assertEquals("Indexing Run R7 is not the active Indexing Run of its Project any more", error.message)
        assertTrue(error.suppressedOfChain().any { it.message == "Indexing Run R7 is not active any more" }, error.stackTraceToString())
        assertEquals(2, issues.stepsTaken)
        assertTrue(issues.closed)
    }

    @Test
    fun `a batch that takes more than 90 s after an update without a renewal lets the Run lease expire`() {
        // `CONTEXT.md`, Run lease: the update after batch 1, at 29.999 s, does not renew the Run lease that ends at 120 s. Batch 2
        // takes 90.001 s, so a later begin at 120 s takes the Project.
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(webIssues))
                    its.sequences[webIssues.id] =
                        FakeBatches(
                            listOf(
                                issueAfter(Duration.ofMillis(29_999), "#1"),
                                issueAfter(Duration.ofMillis(90_001), "#2") { assertTrue(registry.laterBegin()) },
                            ),
                        )

                    start(SelectedSourceKinds(setOf(SourceKind.ITS)))
                    advanceUntilIdle()

                    assertEquals(1, factLog.appended.size)
                    assertEquals(leaseRenewedAfter(Duration.ZERO), registry.leases.last())
                }
            }
        assertEquals("Indexing Run R7 is not the active Indexing Run of its Project any more", error.message)
    }
}

/** The suppressed exceptions of the exception and of each cause: a coroutine may throw a copy that has the exception as its cause. */
private fun Throwable.suppressedOfChain(): List<Throwable> =
    generateSequence(this) {
        it.cause
    }.flatMap { it.suppressed.asSequence() }.toList()

/**
 * A dispatcher that runs each coroutine on [delegate] and records the Job of each coroutine in the order of its first step, so that
 * a test can cancel the coroutine of a run. `asCoroutineDispatcher()` returns the dispatcher of `asExecutor()` again.
 */
private class JobRecordingDispatcher(
    private val delegate: CoroutineDispatcher,
) : CoroutineDispatcher() {
    private val jobs = concurrentList<Job>()

    /** The Job of the first coroutine that the dispatcher ran: `StartIndexingRunUseCase` launches the coroutine of the run first. */
    fun runJob(): Job = jobs.first()

    override fun isDispatchNeeded(context: CoroutineContext): Boolean = delegate.isDispatchNeeded(context)

    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        val job = context.job
        synchronized(jobs) { if (job !in jobs) jobs += job }
        delegate.dispatch(context, block)
    }
}
