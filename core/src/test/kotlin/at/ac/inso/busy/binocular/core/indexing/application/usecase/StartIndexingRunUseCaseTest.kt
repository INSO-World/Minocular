package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `StartIndexingRunUseCase` from the begin to the end of an Indexing Run: the sequence diagram of `indexing-run.md`, and
 * `indexing.md`, section "Reading the Sources". Each test runs the run on a `StandardTestDispatcher` (`core/README.md`, rule 9).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StartIndexingRunUseCaseTest {
    private val calls = mutableListOf<String>()
    private val registry = FakeRunRegistry(calls)
    private val factLog = FakeFactLog(calls)
    private val vcs = FakeVcsSource(calls)
    private val its = FakeItsSource(calls)
    private val ci = FakeCiSource(calls)

    // The Clock reads below the millisecond; `core` truncates every point in time to milliseconds (`core/README.md`, rule 6).
    private val clock = Clock.fixed(Instant.parse("2026-12-04T10:00:00.123456Z"), ZoneOffset.UTC)
    private val startedAt = Instant.parse("2026-12-04T10:00:00.123Z")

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

    private fun TestScope.useCase(): StartIndexingRunUseCase {
        val catalog =
            object : ProjectCatalog {
                override fun projects() = listOf(project)
            }
        val executor = StandardTestDispatcher(testScheduler).asExecutor()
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

            assertEquals(RunStart.Started(runId), start())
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
    fun `a Walk that fails after batch 1 of 3 leaves the Checkpoint of its Ref unchanged`() {
        // `indexing.md`, invariant 6. Until `core` reacts to a Call outcome (`indexing.md`, section "Reaction to a Call outcome"),
        // the Call outcome stops the run with an exception, which ends in the uncaught-exception handler (ADR 0007, amendment of
        // 2026-11-30), so runTest throws the exception at its end.
        val error =
            assertFailsWith<IllegalStateException> {
                runTest {
                    project = Project(projectId, listOf(backendGit))
                    givenOneRef()
                    vcs.walks[main] =
                        FakeBatches(
                            listOf(
                                { CallResult.Success(vcsBatch(listOf(commitB))) },
                                { CallResult.Failure(CallOutcome.Unavailable) },
                                { CallResult.Success(vcsBatch(listOf(commitA))) },
                            ),
                        )

                    start()
                    advanceUntilIdle()

                    assertEquals(listOf(listOf(fact(backendGit, commitB))), factLog.appended.map { it.facts })
                    assertEquals(listOf(null), factLog.appended.map { it.checkpoint })
                }
            }
        assertTrue("Unavailable" in error.message.orEmpty(), error.message)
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

                    vcs.walks[main] = FakeBatches<VcsBatch>(listOf({ CallResult.Failure(CallOutcome.Unavailable) }))
                    useCase.start(projectId, vcsOnly, RunMode.FULL, null, null)
                    advanceUntilIdle()

                    val r8 = IndexingRunId("R8")
                    registry.answer = RunStart.Started(r8)
                    vcs.walks[main] = batches(vcsBatch(listOf(commitB)))
                    useCase.start(projectId, vcsOnly, RunMode.FULL, null, null)
                    advanceUntilIdle()

                    assertEquals(listOf(r8, r8), factLog.runIds)
                    assertEquals(listOf(r8), registry.summaries.map { it.runId })
                }
            }
        assertTrue("Unavailable" in error.message.orEmpty(), error.message)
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
    fun `every read covers all history when the start names no Index window`() =
        runTest {
            givenEachSourceHoldsOneItem()

            start()
            advanceUntilIdle()

            val allHistory = List(4) { IndexWindow.AllHistory }
            assertEquals(allHistory, (its.reads + vcs.reads + ci.reads).map { it.window })
            assertEquals(
                allHistory,
                registry.summaries
                    .single()
                    .sources
                    .map { it.rangeExamined }
            )
        }

    @Test
    fun `every read covers the Index window that the start names`() =
        runTest {
            val window = IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), Instant.parse("2025-01-01T00:00:00Z"))
            givenEachSourceHoldsOneItem()

            start(window = window)
            advanceUntilIdle()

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
}
