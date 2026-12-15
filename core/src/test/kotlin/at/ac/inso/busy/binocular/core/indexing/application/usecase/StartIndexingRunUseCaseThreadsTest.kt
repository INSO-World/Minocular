package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.KindState
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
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
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CancellationException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/**
 * `StartIndexingRunUseCase` on an Executor of real threads (`core/README.md`, rule 9). The Sources of a run read in parallel
 * (`indexing.md`, section "Reading the Sources", rule 1). `core` calls the ports for one Source from one thread at a time, and sends
 * the updates of the run snapshot one after another (`ports.md`, section "Decisions this view fixes"). When one Source ends the run,
 * or the Run lease is lost, every other Source stops before its next append.
 */
class StartIndexingRunUseCaseThreadsTest {
    private val calls = concurrentList<String>()
    private val clock = MutableClock(Instant.parse("2026-12-04T10:00:00Z"))
    private val registry = FakeRunRegistry(calls, clock)
    private val factLog = FakeFactLog(calls)
    private val vcs = FakeVcsSource(calls)
    private val its = FakeItsSource(calls)
    private val ci = FakeCiSource(calls)

    private val projectId = ProjectId("P")
    private val runId = IndexingRunId("R7")
    private val allKinds = SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI))

    // The start order of the four Sources is backend-git, app-issues, web-issues and pipelines.
    private val backendGit = source("backend-git", SourceKind.VCS)
    private val appIssues = source("app-issues", SourceKind.ITS)
    private val webIssues = source("web-issues", SourceKind.ITS)
    private val pipelines = source("pipelines", SourceKind.CI)
    private val four = listOf(backendGit, appIssues, webIssues, pipelines)

    private val sequences = ConcurrentHashMap<SourceId, FakeBatches<*>>()

    // The number of calls of each Source that run at this moment, and the largest such number so far.
    private val busy = ConcurrentHashMap<SourceId, AtomicInteger>()
    private val maxBusy = AtomicInteger()

    private fun source(
        id: String,
        kind: SourceKind,
    ): Source {
        val instance =
            when (kind) {
                SourceKind.VCS -> ProviderInstance.GIT
                SourceKind.ITS -> ProviderInstance(Provider.GITHUB, "github.com")
                SourceKind.CI -> ProviderInstance(Provider.GITLAB, "gitlab.com")
            }
        return Source(SourceId(id), projectId, kind, instance, "https://example.org/$id")
    }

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

    /**
     * Gives the Source [count] batches with 2 distinct items each. [before] runs on the thread of the read of batch n, before the
     * Provider answers: it may wait, and it returns the Call outcome that replaces the batch, or null for the batch.
     */
    private fun give(
        source: Source,
        count: Int,
        before: (Int) -> CallOutcome? = { null },
    ) {
        fun <T> steps(batch: (Int) -> T): FakeBatches<T> =
            FakeBatches((1..count).asSequence().map { n -> { before(n)?.let { CallResult.Failure(it) } ?: CallResult.Success(batch(n)) } })

        val sequence =
            when (source.kind) {
                SourceKind.VCS -> {
                    val main = Branch.Key(source.id, "main")
                    vcs.refs[source.id] = CallResult.Success(listOf(RefHead(main, Commit.Key(hash(source, 0, 0)))))
                    steps { n -> VcsBatch((0..1).map { fact(source, Commit.Key(hash(source, n, it))) }, emptyList(), emptyList()) }
                        .also { vcs.walks[main] = it }
                }

                SourceKind.ITS -> {
                    steps { n -> items(source, EntityKind.ISSUE, n) }.also { its.sequences[source.id] = it }
                }

                SourceKind.CI -> {
                    steps { n -> items(source, EntityKind.PIPELINE_RUN, n) }.also { ci.sequences[source.id] = it }
                }
            }
        sequences[source.id] = sequence
    }

    private fun hash(
        source: Source,
        batch: Int,
        item: Int,
    ): String = "%08x%032x".format(source.id.value.hashCode(), batch * 2L + item)

    private fun items(
        source: Source,
        kind: EntityKind,
        batch: Int,
    ) = ItemBatch((0..1).map { fact(source, TestKey(kind, "${source.id.value}-$batch-$it")) }, Instant.parse("2026-11-20T10:00:00Z"), null)

    /** Runs [work] as one call of the Source, and records how many calls of the Source run at the same time. */
    private fun <T> exclusive(
        sourceId: SourceId,
        work: () -> T,
    ): T {
        val running = busy.computeIfAbsent(sourceId) { AtomicInteger() }
        maxBusy.accumulateAndGet(running.incrementAndGet(), ::maxOf)
        try {
            spin(Duration.ofNanos(50_000))
            return work()
        } finally {
            running.decrementAndGet()
        }
    }

    private fun start(
        executor: Executor,
        project: Project,
    ) {
        val catalog =
            object : ProjectCatalog {
                override fun projects() = listOf(project)
            }
        val useCase = StartIndexingRunUseCase(catalog, registry, factLog, vcs, its, ci, clock, executor)
        assertEquals(RunStart.Started(runId, IndexWindow.AllHistory), useCase.start(projectId, allKinds, RunMode.FULL, null, null))
    }

    @Test
    fun `on 4 threads, the 4 Sources of a run read and append at the same time`() {
        // Each Source waits in its first read, and again in its first append, until every Source is there: on fewer than 4 threads
        // in parallel, a wait ends after 10 s, and the run fails.
        val reading = CountDownLatch(4)
        val readers = ConcurrentHashMap<SourceId, String>()
        four.forEach { source ->
            give(source, 2) { n ->
                if (n == 1) {
                    readers[source.id] = Thread.currentThread().name
                    reading.countDown()
                    check(reading.await(10, TimeUnit.SECONDS)) { "the 4 Sources did not read at the same time" }
                }
                null
            }
        }
        val appending = CountDownLatch(4)
        val appended = ConcurrentHashMap.newKeySet<SourceId>()
        factLog.onAppend = { batch ->
            if (appended.add(checkNotNull(batch.sourceId()))) {
                appending.countDown()
                check(appending.await(10, TimeUnit.SECONDS)) { "the 4 Sources did not append at the same time" }
            }
        }

        TestThreads(4).use { threads ->
            start(threads, Project(projectId, four))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.COMPLETED, summary.end, summary.failureReason)
            assertEquals(4, readers.values.toSet().size)
            assertEquals(4, factLog.maxParallelAppends.get())
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 1 thread, every Source of a run reads, and the Sources take turns after each batch`() {
        four.forEach { give(it, 3) }

        TestThreads(1).use { threads ->
            start(threads, Project(projectId, four))
            threads.awaitIdle()

            assertEquals(RunEnd.COMPLETED, registry.summaries.single().end)
            // Three rounds of one batch of each Source in the start order, then the Checkpoint of the Ref main of backend-git.
            val round = four.map { it.id }
            assertEquals(round + round + round + backendGit.id, factLog.appended.map { it.sourceId() })
        }
    }

    @Test
    fun `on 8 threads, the run counts each item once, sends its updates one at a time, and calls the ports of a Source one at a time`() {
        val sources =
            listOf(
                source("git-a", SourceKind.VCS),
                source("git-b", SourceKind.VCS),
                source("issues-a", SourceKind.ITS),
                source("issues-b", SourceKind.ITS),
                source("issues-c", SourceKind.ITS),
                source("runs-a", SourceKind.CI),
                source("runs-b", SourceKind.CI),
                source("runs-c", SourceKind.CI),
            )
        sources.forEach { source -> give(source, 25) { exclusive(source.id) { null } } }
        factLog.onAppend = { batch -> exclusive(checkNotNull(batch.sourceId())) { } }
        // A slow store widens the time in which two updates of the run snapshot could overlap.
        registry.onUpdate = { spin(Duration.ofNanos(200_000)) }

        TestThreads(8).use { threads ->
            start(threads, Project(projectId, sources.reversed()))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.COMPLETED, summary.end, summary.failureReason)
            assertEquals(sources.map { it.id }, summary.sources.map { it.sourceId })
            assertEquals(List(8) { 50L }, summary.sources.map { it.itemsExamined })
            assertEquals(8 * 25 + 2, factLog.appended.size)
            assertEquals(1, registry.maxParallelUpdates.get())
            assertEquals(1, maxBusy.get())
            val itemsRead = mapOf(SourceKind.VCS to 100L, SourceKind.ITS to 150L, SourceKind.CI to 150L)
            assertEquals(
                itemsRead,
                registry.snapshots
                    .last()
                    .kinds
                    .associate { it.kind to it.itemsRead }
            )
            SourceKind.entries.forEach { kind ->
                val counts = registry.snapshots.map { snapshot -> snapshot.kinds.single { it.kind == kind }.itemsRead }
                assertEquals(counts.sorted(), counts, "the items read of the Source kind $kind went down between two updates")
            }
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 4 threads, a Call outcome of one Source stops each other Source before its next append, and the run finishes as Failed`() {
        // `indexing.md`, section "Reaction to a Call outcome": a warning at once, then each other Source stops, then the finish.
        val others = listOf(backendGit, appIssues, pipelines)
        others.forEach { give(it, 10_000) }
        give(webIssues, 10) { n ->
            if (n == 5) {
                awaitUntil { others.all { factLog.appends(it.id) >= 3 } }
                CallOutcome.Unauthorized
            } else {
                null
            }
        }
        val reason = "Source web-issues answered with the Call outcome Unauthorized, which ends the Indexing Run"
        val atWarning = AtomicReference<Map<SourceId, Int>>()
        registry.onUpdate = { snapshot -> if (reason in snapshot.warnings) atWarning.compareAndSet(null, factLog.appendCounts()) }

        TestThreads(4).use { threads ->
            start(threads, Project(projectId, four))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals(reason, summary.failureReason)
            // A Source that began its append before the warning may finish that append; no Source begins an append after the warning.
            others.forEach { source ->
                val before = checkNotNull(atWarning.get()).getValue(source.id)
                val after = factLog.appends(source.id)
                assertTrue(after <= before + 1, "${source.id.value} stored $after batches, $before of them before the warning")
            }
            assertTrue(sequences.values.all { it.closed })
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 4 threads, a lost Run lease stops each Source before its next append, and the run finishes nothing`() {
        // ADR 0002, amendment "lost Run lease". The FakeFactLog of this test accepts each append, so that only `core` stops the appends.
        four.forEach { give(it, 10_000) }
        val atLoss = AtomicReference<Map<SourceId, Int>>()
        registry.onUpdate = {
            // A later begin takes the Project once the run has stored 12 batches and each Source has stored at least 1, so that each
            // Source has opened its sequence of batches. On a machine with few cores, 3 Sources can store 12 batches before the thread
            // of the fourth Source runs; that Source then stops before it opens a sequence. Each update from this one on answers
            // LEASE_LOST.
            if (!registry.interrupted && factLog.appended.size >= 12 && four.all { factLog.appends(it.id) >= 1 }) {
                registry.interrupted = true
                atLoss.set(factLog.appendCounts())
            }
        }

        TestThreads(4).use { threads ->
            start(threads, Project(projectId, four))
            threads.awaitIdle()

            assertTrue("finish" !in calls)
            assertEquals(emptyList(), registry.summaries)
            four.forEach { source ->
                val before = checkNotNull(atLoss.get()).getValue(source.id)
                val after = factLog.appends(source.id)
                assertTrue(after <= before + 1, "${source.id.value} stored $after batches, $before of them before the Run lease was lost")
            }
            assertTrue(sequences.values.all { it.closed })
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 4 threads, a Cancellation stops each Source before its next append, and the cancelled run counts every stored batch`() {
        // `indexing.md`, section "Cancellation". A second process records the Cancellation once the run has stored 12 batches and each
        // Source has stored at least 1; each update from this one on answers that a Cancellation is recorded.
        four.forEach { source ->
            give(source, 10_000) { n ->
                // No Source can read all its batches before a Source whose thread starts late has stored its batch 1.
                if (n == 2) awaitUntil { four.all { factLog.appends(it.id) >= 1 } }
                null
            }
        }
        val cancel = CancelIndexingRunUseCase(registry, clock)
        val atCancellation = AtomicReference<Map<SourceId, Int>>()
        registry.onUpdate = {
            if (!registry.cancellationRecorded && factLog.appended.size >= 12 && four.all { factLog.appends(it.id) >= 1 }) {
                atCancellation.set(factLog.appendCounts())
                assertEquals(CancelResult.Cancelling, cancel.cancel(runId))
            }
        }

        TestThreads(4).use { threads ->
            start(threads, Project(projectId, four))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end)
            // A Source that began its append before the Cancellation may finish that append; no Source begins an append after it.
            four.forEach { source ->
                val before = checkNotNull(atCancellation.get()).getValue(source.id)
                val after = factLog.appends(source.id)
                assertTrue(after <= before + 1, "${source.id.value} stored $after batches, $before of them before the Cancellation")
            }
            // Each batch holds 2 items, and the Run summary counts every stored batch, also a batch that ended after the Cancellation.
            assertEquals(four.map { it.id to 2L * factLog.appends(it.id) }, summary.sources.map { it.sourceId to it.itemsExamined })
            assertEquals(
                setOf(KindState.CANCELLED),
                registry.snapshots
                    .last()
                    .kinds
                    .map { it.state }
                    .toSet()
            )
            assertTrue(factLog.appended.none { it.checkpoint is VcsCheckpoint })
            assertTrue(sequences.values.all { it.closed })
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 2 threads, a Call outcome that a Source receives after the Cancellation adds no warning, and the run ends as Cancelled`() {
        // `indexing.md`, section "Cancellation": web-issues begins the call of its batch 2 and waits in the call. The next update of
        // backend-git after a stored batch of backend-git records the Cancellation, and web-issues then receives Unauthorized. Without
        // a stored batch, the first update of backend-git could record the Cancellation before backend-git opens its Walk.
        // backend-git holds more batches than it can store before web-issues begins its batch 2, also when the thread of web-issues
        // starts late, so an update of backend-git always follows the begin of that call. The Cancellation stops backend-git.
        val inCall = CountDownLatch(1)
        val cancelled = CountDownLatch(1)
        give(backendGit, 1_000_000)
        give(webIssues, 10) { n ->
            if (n == 2) {
                inCall.countDown()
                check(cancelled.await(10, TimeUnit.SECONDS)) { "no Cancellation within 10 s" }
                CallOutcome.Unauthorized
            } else {
                null
            }
        }
        val cancel = CancelIndexingRunUseCase(registry, clock)
        registry.onUpdate = {
            if (inCall.count == 0L && factLog.appends(backendGit.id) >= 1 && !registry.cancellationRecorded) {
                assertEquals(CancelResult.Cancelling, cancel.cancel(runId))
                cancelled.countDown()
            }
        }

        TestThreads(2).use { threads ->
            start(threads, Project(projectId, listOf(backendGit, webIssues)))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end)
            assertNull(summary.failureReason)
            assertTrue(registry.snapshots.none { snapshot -> snapshot.warnings.any { "Unauthorized" in it } })
            assertEquals(2, sequences.getValue(webIssues.id).stepsTaken)
            assertTrue(sequences.values.all { it.closed })
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    /**
     * Runs backend-git and web-issues on 2 threads. web-issues waits in the append of its batch 2 until [stopRun], which runs on the
     * thread of backend-git, has stopped the run and the task that stopped the run has ended. The append then throws. Returns the last
     * run snapshot.
     */
    private fun appendThatThrowsAfter(stopRun: (inAppend: CountDownLatch, stopped: () -> Unit) -> Unit): RunSnapshot {
        val inAppend = CountDownLatch(1)
        val stoppingTask = AtomicReference<Long>()
        give(webIssues, 10)

        TestThreads(2).use { threads ->
            stopRun(inAppend) { stoppingTask.set(threads.currentTask()) }
            factLog.onAppend = { batch ->
                if (batch.sourceId() == webIssues.id && factLog.appends(webIssues.id) == 1) {
                    inAppend.countDown()
                    awaitUntil { stoppingTask.get() != null }
                    threads.awaitEnd(stoppingTask.get())
                    throw IllegalStateException("disk full")
                }
            }

            start(threads, Project(projectId, listOf(backendGit, webIssues)))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
            assertEquals(listOf("disk full"), threads.uncaught.map { it.message })
            assertEquals(1, factLog.appends(webIssues.id))
            assertTrue(sequences.values.all { it.closed })
        }
        return registry.snapshots.last()
    }

    @Test
    fun `on 2 threads, an exception of a port after a Cancellation ends the run as Failed, and core throws the exception again`() {
        // `indexing.md`, section "Cancellation", and ADR 0007, row 3. The update after batch 2 of backend-git records the Cancellation.
        val cancel = CancelIndexingRunUseCase(registry, clock)
        val last =
            appendThatThrowsAfter { inAppend, stopped ->
                give(backendGit, 10) { n ->
                    if (n == 2) check(inAppend.await(10, TimeUnit.SECONDS)) { "web-issues did not reach its batch 2 within 10 s" }
                    null
                }
                registry.onUpdate = {
                    if (factLog.appends(backendGit.id) == 2 && !registry.cancellationRecorded) {
                        assertEquals(CancelResult.Cancelling, cancel.cancel(runId))
                        stopped()
                    }
                }
            }

        assertEquals(2, factLog.appends(backendGit.id))
        assertTrue(last.kinds.none { it.state == KindState.CANCELLED })
    }

    @Test
    fun `on 2 threads, an exception of a port after a Call outcome is the reason of the failure, and core throws the exception again`() {
        // `indexing.md`, section "Cancellation", and ADR 0007, row 3. The warning of the Call outcome stays in the run snapshot.
        val last =
            appendThatThrowsAfter { inAppend, stopped ->
                give(backendGit, 10) { n ->
                    if (n == 2) {
                        check(inAppend.await(10, TimeUnit.SECONDS)) { "web-issues did not reach its batch 2 within 10 s" }
                        stopped()
                        CallOutcome.Unauthorized
                    } else {
                        null
                    }
                }
            }

        assertEquals(1, factLog.appends(backendGit.id))
        assertTrue("Source backend-git answered with the Call outcome Unauthorized, which ends the Indexing Run" in last.warnings)
    }

    @Test
    fun `on 2 threads, a Walk that ends after the Run lease is lost appends no Checkpoint of its Ref`() {
        // ADR 0002, amendment "lost Run lease": `core` appends nothing more, also not the Checkpoint of a Ref whose Walk has ended.
        // backend-git stores its only batch of main, and the Walk of main then ends only once an update of web-issues has answered
        // LEASE_LOST.
        val main = Branch.Key(backendGit.id, "main")
        val lost = CountDownLatch(1)
        vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, Commit.Key(hash(backendGit, 1, 0)))))
        val walk =
            FakeBatches(
                sequence<() -> CallResult<VcsBatch>> {
                    yield {
                        CallResult.Success(
                            VcsBatch(listOf(fact(backendGit, Commit.Key(hash(backendGit, 1, 0)))), emptyList(), emptyList())
                        )
                    }
                    check(lost.await(10, TimeUnit.SECONDS)) { "the Run lease was not lost within 10 s" }
                },
            )
        vcs.walks[main] = walk
        sequences[backendGit.id] = walk
        // web-issues reads its only batch once the update after the batch of backend-git is stored. The condition reads a copy of the
        // snapshots, because backend-git adds snapshots while web-issues waits.
        val firstBatchStored = { snapshot: RunSnapshot -> snapshot.kinds.any { it.kind == SourceKind.VCS && it.itemsRead == 1L } }
        give(webIssues, 1) {
            awaitUntil { registry.snapshots.toList().any(firstBatchStored) }
            null
        }
        registry.onUpdate = {
            if (!registry.interrupted && factLog.appends(webIssues.id) == 1) {
                registry.interrupted = true
                lost.countDown()
            }
        }

        TestThreads(2).use { threads ->
            start(threads, Project(projectId, listOf(backendGit, webIssues)))
            threads.awaitIdle()

            assertEquals(emptyList(), factLog.appended.mapNotNull { it.checkpoint as? VcsCheckpoint })
            assertTrue("finish" !in calls)
            assertTrue(walk.closed)
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 2 threads, each of two Call outcomes in flight records a warning, and the first one is the reason of the failure`() {
        // Both Sources wait until each has begun its call, so the first Call outcome cannot stop the call of the other Source.
        val inCall = CountDownLatch(2)
        val sources = listOf(appIssues, webIssues)
        sources.forEach { source ->
            give(source, 3) {
                inCall.countDown()
                check(inCall.await(10, TimeUnit.SECONDS)) { "the 2 Sources did not call at the same time" }
                CallOutcome.Unauthorized
            }
        }

        TestThreads(2).use { threads ->
            start(threads, Project(projectId, sources))
            threads.awaitIdle()

            val warnings =
                registry.snapshots
                    .last()
                    .warnings
                    .filter { "Unauthorized" in it }
            assertEquals(
                sources.map { "Source ${it.id.value} answered with the Call outcome Unauthorized, which ends the Indexing Run" }.toSet(),
                warnings.toSet(),
            )
            assertEquals(2, warnings.size)
            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals(warnings.first(), summary.failureReason)
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 2 threads, a Cancellation during the append of a Checkpoint starts no Walk of the next Ref`() {
        // backend-git waits in the append of the Checkpoint of main until an update of web-issues has recorded the Cancellation.
        val main = Branch.Key(backendGit.id, "main")
        val next = Branch.Key(backendGit.id, "next")
        give(backendGit, 1)
        give(webIssues, 1_000_000)
        vcs.refs[backendGit.id] =
            CallResult.Success(
                listOf(RefHead(main, Commit.Key(hash(backendGit, 0, 0))), RefHead(next, Commit.Key(hash(backendGit, 0, 1))))
            )
        val walkOfNext = FakeBatches<VcsBatch>(listOf({ throw IllegalStateException("the Walk of next must not start") }))
        vcs.walks[next] = walkOfNext
        val inCheckpoint = CountDownLatch(1)
        val cancelled = CountDownLatch(1)
        factLog.onAppend = { batch ->
            if (batch.checkpoint is VcsCheckpoint) {
                inCheckpoint.countDown()
                check(cancelled.await(10, TimeUnit.SECONDS)) { "no Cancellation within 10 s" }
                // The update that records the Cancellation runs under the lock of the run, and web-issues stops after the update.
                awaitUntil { sequences.getValue(webIssues.id).closed }
            }
        }
        val cancel = CancelIndexingRunUseCase(registry, clock)
        registry.onUpdate = {
            // Without a stored batch, web-issues could stop before it opens its sequence, and the sequence would never close.
            if (inCheckpoint.count == 0L && factLog.appends(webIssues.id) >= 1 && !registry.cancellationRecorded) {
                assertEquals(CancelResult.Cancelling, cancel.cancel(runId))
                cancelled.countDown()
            }
        }

        TestThreads(2).use { threads ->
            start(threads, Project(projectId, listOf(backendGit, webIssues)))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.CANCELLED, summary.end, summary.failureReason)
            assertEquals(listOf("walk backend-git main"), calls.toList().filter { it.startsWith("walk") })
            assertEquals(0, walkOfNext.stepsTaken)
            // The append of the Checkpoint of main began before the Cancellation, so the Checkpoint stays stored.
            assertEquals(listOf(main), factLog.appended.mapNotNull { (it.checkpoint as? VcsCheckpoint)?.ref })
            assertEquals(emptyList(), threads.uncaught)
        }
    }

    @Test
    fun `on 2 threads, when the Run lease is lost and the close of another Source throws, the run finishes nothing and throws`() {
        // web-issues stops after backend-git has lost the Run lease, and its close throws before backend-git closes its Walk.
        val inCall = CountDownLatch(1)
        val closing = CountDownLatch(1)
        give(backendGit, 5)
        give(webIssues, 5) { n ->
            if (n == 2) {
                inCall.countDown()
                check(closing.await(10, TimeUnit.SECONDS)) { "backend-git did not stop within 10 s" }
            }
            null
        }
        factLog.onAppend = { batch ->
            if (batch.sourceId() == backendGit.id) {
                check(inCall.await(10, TimeUnit.SECONDS)) { "web-issues did not reach its batch 2 within 10 s" }
                registry.interrupted = true
            }
        }
        val failedTask = AtomicReference<Long>()

        TestThreads(2).use { threads ->
            sequences.getValue(webIssues.id).onClose = {
                failedTask.set(threads.currentTask())
                throw IllegalStateException("connection reset")
            }
            sequences.getValue(backendGit.id).onClose = {
                closing.countDown()
                awaitUntil { failedTask.get() != null }
                threads.awaitEnd(failedTask.get())
            }

            start(threads, Project(projectId, listOf(backendGit, webIssues)))
            threads.awaitIdle()

            assertTrue("finish" !in calls)
            assertEquals(listOf("connection reset"), threads.uncaught.map { it.message })
            assertTrue(sequences.values.all { it.closed })
        }
    }

    /**
     * Runs backend-git and web-issues on 2 threads. The first append of web-issues throws [first]. backend-git is in its own first
     * append at that moment, goes on only after the task that threw has ended, and then runs [second]. Returns the exceptions that
     * reached the uncaught-exception handler.
     */
    private fun appendsThatThrow(
        first: Throwable,
        second: () -> Unit,
    ): List<Throwable> {
        val inAppend = CountDownLatch(1)
        val failedTask = AtomicReference<Long>()
        give(backendGit, 5)
        give(webIssues, 5)
        TestThreads(2).use { threads ->
            factLog.onAppend = { batch ->
                if (batch.sourceId() == webIssues.id) {
                    check(inAppend.await(10, TimeUnit.SECONDS)) { "backend-git did not reach its append within 10 s" }
                    failedTask.set(threads.currentTask())
                    throw first
                }
                inAppend.countDown()
                awaitUntil { failedTask.get() != null }
                threads.awaitEnd(failedTask.get())
                second()
            }

            start(threads, Project(projectId, listOf(backendGit, webIssues)))
            threads.awaitIdle()
            return threads.uncaught.toList()
        }
    }

    @Test
    fun `on 2 threads, when the Run lease is lost after an exception of a port, the run finishes nothing and throws the exception`() {
        // The update after the append of backend-git answers LEASE_LOST, after web-issues has ended with the exception.
        val uncaught = appendsThatThrow(IllegalStateException("disk full")) { registry.interrupted = true }

        assertTrue("finish" !in calls)
        assertEquals(listOf("disk full"), uncaught.map { it.message })
    }

    @Test
    fun `on 2 threads, the first of two exceptions is the reason of the failure, and core attaches the second one as suppressed`() {
        val first = IllegalStateException("disk full")
        val second = IllegalStateException("connection reset")

        val uncaught = appendsThatThrow(first) { throw second }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
        assertEquals(listOf<Throwable>(first), uncaught)
        assertTrue(second in first.suppressed)
    }

    @Test
    fun `on 2 threads, a CancellationException of a port stays the reason of the failure when another port throws after it`() {
        // No assertion on uncaught exceptions: kotlinx-coroutines hands a CancellationException to no handler.
        val first = CancellationException("the store closed")
        val second = IllegalStateException("connection reset")

        appendsThatThrow(first) { throw second }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.util.concurrent.CancellationException: the store closed", summary.failureReason)
        assertTrue(second in first.suppressed)
    }

    /**
     * Runs the Project on 1 thread, with an Executor that rejects each task for which [rejects] returns true, and waits until the
     * coroutine of the run has ended. kotlinx-coroutines ends a rejected coroutine on a thread of its own, so the TestThreads do not
     * know when the run has ended. [rejects] receives the number of the task: task 1 starts the run, and the next tasks start the
     * Sources in the start order. On 1 thread, no Source reads before the run has handed over the start of every Source.
     */
    private fun runWithRejections(
        project: Project,
        rejects: (Int) -> Boolean,
    ) {
        TestThreads(1).use { threads ->
            val tasks = AtomicInteger()
            val rejecting =
                Executor { task ->
                    if (rejects(tasks.incrementAndGet())) throw RejectedExecutionException("the Executor rejects the task")
                    threads.execute(task)
                }
            val dispatcher = JobRecordingDispatcher(rejecting.asCoroutineDispatcher())
            start(dispatcher.asExecutor(), project)
            runBlocking { withTimeout(10_000.milliseconds) { dispatcher.runJob().join() } }
        }
    }

    @Test
    fun `when the Executor rejects the start of one Source, the run ends as Failed and stops each other Source`() {
        // The Executor rejects only task 3, the start of web-issues, so the coroutine of the run stays active.
        give(backendGit, 1_000_000)
        give(webIssues, 1)

        runWithRejections(Project(projectId, listOf(backendGit, webIssues))) { task -> task == 3 }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.util.concurrent.CancellationException: The task was rejected", summary.failureReason)
        assertEquals(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI), summary.kindsNotRead)
        assertTrue(factLog.appends(backendGit.id) < 1_000_000)
        assertEquals(0, factLog.appends(webIssues.id))
    }

    @Test
    fun `when the Executor shuts down before the Sources start, the run finishes nothing`() {
        // The Executor rejects the start of web-issues and then the next step of the run, which cancels the coroutine of the run.
        give(webIssues, 1)

        runWithRejections(Project(projectId, listOf(webIssues))) { task -> task > 1 }

        assertTrue("finish" !in calls)
        assertEquals(0, sequences.getValue(webIssues.id).stepsTaken)
    }

    @Test
    fun `when a port throws while the Executor shuts down, the exception of the port is the reason of the failure`() {
        // ADR 0007, row 3. The Executor shuts down during the append that throws, so it rejects the next step of the run.
        val shutDown = AtomicBoolean()
        give(webIssues, 3)
        factLog.onAppend = {
            shutDown.set(true)
            throw IllegalStateException("disk full")
        }

        runWithRejections(Project(projectId, listOf(webIssues))) { shutDown.get() }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
    }

    @Test
    fun `on 4 threads, an exception of one Source fails the run, stops each other Source and reaches the uncaught-exception handler`() {
        // ADR 0007, row 3, and amendment of 2026-11-30. Each other Source stores 2 batches and then waits in the read of its batch 3.
        // The append of batch 3 of pipelines then throws. The exception cancels the coroutine of each other Source before the task
        // that threw ends, and each other Source goes on only after that task has ended. Each other Source must then stop before
        // it appends its batch 3.
        val others = listOf(backendGit, appIssues, webIssues)
        val waiting = CountDownLatch(others.size)
        val failedTask = AtomicReference<Long>()

        TestThreads(4).use { threads ->
            others.forEach { source ->
                give(source, 10_000) { n ->
                    if (n == 3) {
                        waiting.countDown()
                        awaitUntil { failedTask.get() != null }
                        threads.awaitEnd(failedTask.get())
                    }
                    null
                }
            }
            give(pipelines, 10_000) { n ->
                if (n == 3) check(waiting.await(10, TimeUnit.SECONDS)) { "the other Sources did not reach their batch 3 within 10 s" }
                null
            }
            factLog.onAppend = { batch ->
                if (batch.sourceId() == pipelines.id && factLog.appends(pipelines.id) == 2) {
                    failedTask.set(threads.currentTask())
                    throw IllegalStateException("disk full")
                }
            }

            start(threads, Project(projectId, four))
            threads.awaitIdle()

            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
            assertEquals(listOf("disk full"), threads.uncaught.map { it.message })
            assertEquals(four.associate { it.id to 2 }, factLog.appendCounts())
            assertTrue(sequences.values.all { it.closed })
        }
    }
}

/**
 * An Executor of real threads that knows when a run has no step left. Each step of a coroutine of the run is one task, and a
 * coroutine hands its next step to the Executor before its current step ends, so no task is left only when the run has ended.
 * Each thread records each exception that reaches its uncaught-exception handler (ADR 0007, amendment of 2026-11-30).
 */
class TestThreads(
    threads: Int,
) : Executor,
    AutoCloseable {
    val uncaught = concurrentList<Throwable>()
    private val pending = AtomicInteger()

    // Each task gets a number of its own, also when a coroutine hands the Executor the same Runnable for its next step.
    private val lastTask = AtomicLong()
    private val runningTask = ThreadLocal<Long>()
    private val endedTasks = ConcurrentHashMap.newKeySet<Long>()
    private val pool: ExecutorService =
        Executors.newFixedThreadPool(threads) { task ->
            Thread(task).apply {
                isDaemon = true
                setUncaughtExceptionHandler { _, failure -> uncaught += failure }
            }
        }

    override fun execute(task: Runnable) {
        pending.incrementAndGet()
        val number = lastTask.incrementAndGet()
        pool.execute {
            runningTask.set(number)
            try {
                task.run()
            } finally {
                runningTask.remove()
                endedTasks += number
                pending.decrementAndGet()
            }
        }
    }

    /** The number of the task that runs on the calling thread. */
    fun currentTask(): Long = checkNotNull(runningTask.get()) { "the calling thread runs no task of the Executor" }

    /** Waits until the task with the number has ended, for at most 10 s. */
    fun awaitEnd(task: Long) = awaitUntil { task in endedTasks }

    /** Waits until no task is left, for at most 60 s. */
    fun awaitIdle() = awaitUntil(Duration.ofSeconds(60)) { pending.get() == 0 }

    override fun close() {
        pool.shutdownNow()
    }
}

/** Waits until the condition holds, and fails when the condition does not hold within the timeout. */
private fun awaitUntil(
    timeout: Duration = Duration.ofSeconds(10),
    condition: () -> Boolean,
) {
    val deadline = System.nanoTime() + timeout.toNanos()
    while (!condition()) {
        check(System.nanoTime() < deadline) { "the condition did not hold within $timeout" }
        Thread.sleep(1)
    }
}

/** Keeps the thread busy for the duration, without a sleep, whose shortest time on Windows is far longer than the duration. */
private fun spin(duration: Duration) {
    val end = System.nanoTime() + duration.toNanos()
    while (System.nanoTime() < end) Thread.onSpinWait()
}
