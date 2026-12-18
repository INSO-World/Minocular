package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeCiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeFactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeVcsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.sourceId
import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.SourceKindProgress
import at.ac.inso.busy.binocular.core.indexing.domain.aVcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.anItemBatch
import at.ac.inso.busy.binocular.core.project.application.port.outbound.FakeProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.aProject
import at.ac.inso.busy.binocular.core.project.domain.aSource
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Timeout
import java.time.Duration
import java.time.Instant
import java.util.Locale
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
import java.util.concurrent.locks.LockSupport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/**
 * Proves the class `StartIndexingRunUseCase` on an Executor of real threads (`core/README.md`, rule 9): the Sources of an Indexing
 * Run read in parallel (`indexing.md`, section "Reading the Sources", rule 1), `core` calls the ports for one Source from one thread
 * at a time, and sends the updates of the run snapshot one after another (`ports.md`, section "Decisions this view fixes"). The
 * class also proves the end of an Indexing Run whose Executor rejects a task (ADR 0007, row 3, and amendment of 2026-12-09).
 */
class StartIndexingRunUseCaseThreadsTest {
    private val projectId = ProjectId("P")
    private val runId = IndexingRunId("R7")

    // The start order of the four Sources is backend-git, app-issues, web-issues and pipelines.
    private val backendGit = aSource("backend-git", SourceKind.VCS)
    private val appIssues = aSource("app-issues", SourceKind.ITS)
    private val webIssues = aSource("web-issues", SourceKind.ITS)
    private val pipelines = aSource("pipelines", SourceKind.CI)
    private val four = listOf(backendGit, appIssues, webIssues, pipelines)

    // The start order of the eight Sources, the reverse of their order in the Project configuration.
    private val eight =
        listOf(
            aSource("git-a", SourceKind.VCS),
            aSource("git-b", SourceKind.VCS),
            aSource("issues-a", SourceKind.ITS),
            aSource("issues-b", SourceKind.ITS),
            aSource("issues-c", SourceKind.ITS),
            aSource("runs-a", SourceKind.CI),
            aSource("runs-b", SourceKind.CI),
            aSource("runs-c", SourceKind.CI),
        )

    private val clock = MutableClock(Instant.parse("2026-12-04T10:00:00Z"))
    private val calls = concurrentList<String>()
    private val registry = FakeRunRegistry(calls, clock)
    private val factLog = FakeFactLog(calls)
    private val vcs = FakeVcsSource(calls)
    private val its = FakeItsSource(calls)
    private val ci = FakeCiSource(calls)
    private val providers = TestProviders(vcs, its, ci)

    @Test
    @Timeout(60)
    fun `on 4 threads, the 4 Sources of an Indexing Run read at the same time`() {
        // Each Source waits in the read of its batch 1 until every Source is there. On fewer than 4 threads in parallel, the wait
        // ends after 10 s, and the Indexing Run fails with the reason that the wait states.
        val reading = CountDownLatch(4)
        providers.giveEach(four, 2, atBatch = 1) {
            reading.countDown()
            check(reading.await(10, TimeUnit.SECONDS)) { "the 4 Sources did not read at the same time" }
            null
        }

        TestThreads(4).runToEnd(aProject(four))

        val summary = registry.summaries.single()
        assertEquals(RunEnd.COMPLETED, summary.end, summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `on 4 threads, the 4 Sources of an Indexing Run append at the same time`() {
        providers.giveEach(four, 2)
        givenTheFirstAppendsOfTheSourcesMeet(four)

        TestThreads(4).runToEnd(aProject(four))

        assertEquals(4, factLog.maxParallelAppends.get())
    }

    @Test
    @Timeout(60)
    fun `on 1 thread, the Sources of an Indexing Run take turns after each batch`() {
        providers.giveEach(four, 3)

        TestThreads(1).runToEnd(aProject(four))

        // Three rounds of one batch of each Source in the start order, then the Checkpoint of the Ref main of backend-git.
        val round = four.map { it.id }
        assertEquals(round + round + round + backendGit.id, factLog.appended.map { it.sourceId() })
    }

    @Test
    @Timeout(60)
    fun `on 8 threads, the Run summary counts each item of each Source once`() {
        givenTheEightSourcesHold25BatchesEach()

        TestThreads(8).runToEnd(aProject(eight.reversed()))

        // Each batch holds 2 distinct items.
        assertEquals(
            List(8) { 50L },
            registry.summaries
                .single()
                .sources
                .map { it.itemsExamined }
        )
    }

    @Test
    @Timeout(60)
    fun `on 8 threads, the last run snapshot counts each item of each Source kind once`() {
        givenTheEightSourcesHold25BatchesEach()

        TestThreads(8).runToEnd(aProject(eight.reversed()))

        // 2 VCS Sources, 3 ITS Sources and 3 CI Sources, each with 25 batches of 2 distinct items.
        val itemsRead = mapOf(SourceKind.VCS to 100L, SourceKind.ITS to 150L, SourceKind.CI to 150L)
        assertEquals(
            itemsRead,
            registry.snapshots
                .last()
                .kinds
                .associate { it.kind to it.itemsRead }
        )
    }

    @Test
    @Timeout(60)
    fun `on 8 threads, the items read of a Source kind never go down from one update of the run snapshot to the next`() {
        givenTheEightSourcesHold25BatchesEach()

        TestThreads(8).runToEnd(aProject(eight.reversed()))

        val itemsRead = SourceKind.entries.associateWith { kind -> registry.snapshots.map { it.kind(kind).itemsRead } }
        assertEquals(itemsRead.mapValues { it.value.sorted() }, itemsRead)
    }

    @Test
    @Timeout(60)
    fun `on 8 threads, an Indexing Run sends its updates of the run snapshot one at a time`() {
        givenTheEightSourcesHold25BatchesEach()

        TestThreads(8).runToEnd(aProject(eight.reversed()))

        assertEquals(1, registry.maxParallelUpdates.get())
    }

    @Test
    @Timeout(60)
    fun `on 8 threads, an Indexing Run calls the ports of a Source one at a time`() {
        givenTheEightSourcesHold25BatchesEach()

        TestThreads(8).runToEnd(aProject(eight.reversed()))

        assertEquals(1, providers.maxBusy.get())
    }

    @Test
    @Timeout(60)
    fun `when the Executor rejects the start of one Source, the Indexing Run ends as Failed with the rejection as the reason`() {
        // The Executor rejects only task 3, the start of web-issues, so the coroutine of the Indexing Run stays active.
        providers.give(backendGit, 1_000_000)
        providers.give(webIssues, 1)

        runWithRejections(aProject(listOf(backendGit, webIssues))) { task -> task == 3 }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.util.concurrent.CancellationException: The task was rejected", summary.failureReason)
    }

    @Test
    @Timeout(60)
    fun `when the Executor rejects the start of one Source, the Indexing Run stops each other Source`() {
        // backend-git holds more batches than it can read before the Indexing Run stops it.
        providers.give(backendGit, 1_000_000)
        providers.give(webIssues, 1)

        runWithRejections(aProject(listOf(backendGit, webIssues))) { task -> task == 3 }

        assertTrue(factLog.appends(backendGit.id) < 1_000_000, "backend-git stored all its batches")
    }

    @Test
    @Timeout(60)
    fun `when the Executor rejects the start of one Source, the Run summary names each selected Source kind as not read`() {
        providers.give(backendGit, 1_000_000)
        providers.give(webIssues, 1)

        runWithRejections(aProject(listOf(backendGit, webIssues))) { task -> task == 3 }

        assertEquals(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI), registry.summaries.single().kindsNotRead)
    }

    @Test
    @Timeout(60)
    fun `when the Executor shuts down before the Sources start, the Indexing Run finishes nothing`() {
        // The Executor rejects the start of web-issues and then the next step of the Indexing Run, which cancels the coroutine of the
        // Indexing Run.
        providers.give(webIssues, 1)

        runWithRejections(aProject(listOf(webIssues))) { task -> task > 1 }

        assertTrue("finish" !in calls)
    }

    @Test
    @Timeout(60)
    fun `when the Executor shuts down before the Sources start, no Source reads`() {
        providers.give(webIssues, 1)

        runWithRejections(aProject(listOf(webIssues))) { task -> task > 1 }

        assertEquals(0, providers.sequences.getValue(webIssues.id).stepsTaken)
    }

    @Test
    @Timeout(60)
    fun `when a port throws while the Executor shuts down, the exception of the port is the reason of the failure`() {
        // ADR 0007, row 3. The Executor shuts down during the append that throws, so it rejects the next step of the Indexing Run.
        val shutDown = AtomicBoolean()
        providers.give(webIssues, 3)
        factLog.beforeAppend(1) {
            shutDown.set(true)
            throw IllegalStateException("disk full")
        }

        runWithRejections(aProject(listOf(webIssues))) { shutDown.get() }

        val summary = registry.summaries.single()
        assertEquals(RunEnd.FAILED, summary.end)
        assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
    }

    /** Starts an Indexing Run of the Project on the Executor; the begin must start the Indexing Run. */
    private fun start(
        executor: Executor,
        project: Project,
    ) {
        val useCase = StartIndexingRunUseCase(FakeProjectCatalog(project), registry, factLog, vcs, its, ci, clock, executor)
        val start = useCase.start(projectId, SelectedSourceKinds(SourceKind.entries.toSet()), RunMode.FULL, null, null)
        check(start == RunStart.Started(runId, IndexWindow.AllHistory)) { "the begin answered $start" }
    }

    /**
     * Runs an Indexing Run of the Project on the threads until no task is left, and closes the threads. Returns the uncaught
     * exceptions.
     */
    private fun TestThreads.runToEnd(project: Project): List<Throwable> =
        use {
            start(it, project)
            it.awaitIdle()
            it.uncaught.toList()
        }

    /**
     * Runs the Project on 1 thread, with an Executor that rejects each task for which the function returns true, and waits until the
     * coroutine of the run has ended. kotlinx-coroutines ends a rejected coroutine on a thread of its own, so the TestThreads do not
     * know when the run has ended. The function receives the number of the task: task 1 starts the run, and the next tasks start the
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
            val jobs = JobRecordingDispatcher(rejecting.asCoroutineDispatcher())
            start(jobs.asExecutor(), project)
            runBlocking { withTimeout(10_000.milliseconds) { jobs.runJob().join() } }
        }
    }

    /** The first append of each of the Sources waits until the first append of every one of the Sources has begun, for at most 10 s. */
    private fun givenTheFirstAppendsOfTheSourcesMeet(sources: List<Source>) {
        val appending = CountDownLatch(sources.size)
        sources.forEach { source ->
            factLog.beforeAppend(1, source.id) {
                appending.countDown()
                check(appending.await(10, TimeUnit.SECONDS)) { "the ${sources.size} Sources did not append at the same time" }
            }
        }
    }

    /** Each of the 8 Sources holds 25 batches. Each call of a port for a Source records how many calls of the Source run at once. */
    private fun givenTheEightSourcesHold25BatchesEach() {
        providers.giveEach(eight, 25) { source -> providers.exclusive(source.id) { null } }
        factLog.onAppend = { batch -> providers.exclusive(checkNotNull(batch.sourceId())) { } }
        // A slow store widens the time in which two updates of the run snapshot could overlap.
        registry.onUpdate = { spin(Duration.ofNanos(200_000)) }
    }

    private fun RunSnapshot.kind(kind: SourceKind): SourceKindProgress = kinds.single { it.kind == kind }
}

/**
 * An Executor of real threads that knows when a run has no step left. Each step of a coroutine of the run is one task, and a
 * coroutine hands its next step to the Executor before its current step ends, so no task is left only when the run has ended.
 * Each thread records each exception that reaches its uncaught-exception handler (ADR 0007, amendment of 2026-11-30). The pool
 * creates its threads at the first task, so a test may create the Executor before it gives the fakes their behaviour.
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

    /** Waits until no task is left, for at most 50 s, so that the wait fails before the `@Timeout(60)` of the test. */
    fun awaitIdle() = awaitUntil(Duration.ofSeconds(50)) { pending.get() == 0 }

    override fun close() {
        pool.shutdownNow()
    }
}

/**
 * The Providers behind the Sources of an Indexing Run on real threads: gives each Source its batches through the fakes of the Source
 * ports, and records how many calls of one Source run at the same time.
 */
class TestProviders(
    private val vcs: FakeVcsSource,
    private val its: FakeItsSource,
    private val ci: FakeCiSource,
) {
    /** The sequence of batches of each Source; for a VCS Source, the Walk of its Ref main. */
    val sequences = ConcurrentHashMap<SourceId, FakeBatches<*>>()

    /** The largest number of calls of one Source that ran at the same time inside [exclusive]. */
    val maxBusy = AtomicInteger()
    private val busy = ConcurrentHashMap<SourceId, AtomicInteger>()

    /**
     * Gives the Source the number of batches with 2 distinct items each; a VCS Source gets the one Ref main. The function runs on the
     * thread of the read of each batch, or only of the batch with the number [atBatch] when given, before the Provider answers: it
     * may wait, and it returns the Call outcome that replaces the batch, or null for the batch.
     */
    fun give(
        source: Source,
        count: Int,
        atBatch: Int? = null,
        before: () -> CallOutcome? = { null },
    ) {
        fun outcome(batch: Int): CallOutcome? = if (atBatch == null || atBatch == batch) before() else null

        fun <T> steps(batch: (Int) -> T): FakeBatches<T> =
            FakeBatches((1..count).asSequence().map { n -> { outcome(n)?.let { CallResult.Failure(it) } ?: CallResult.Success(batch(n)) } })

        val sequence =
            when (source.kind) {
                SourceKind.VCS -> {
                    val main = Branch.Key(source.id, "main")
                    vcs.refs[source.id] = CallResult.Success(listOf(RefHead(main, commit(source, 0, 0))))
                    steps { n -> aVcsBatch(source, listOf(commit(source, n, 0), commit(source, n, 1))) }.also { vcs.walks[main] = it }
                }

                SourceKind.ITS -> {
                    steps { n -> anItemBatch(source, EntityKind.ISSUE, items(source, n)) }.also { its.sequences[source.id] = it }
                }

                SourceKind.CI -> {
                    steps { n -> anItemBatch(source, EntityKind.PIPELINE_RUN, items(source, n)) }.also { ci.sequences[source.id] = it }
                }
            }
        sequences[source.id] = sequence
    }

    /** Gives each of the Sources the number of batches, as [give] does; the function receives the Source. */
    fun giveEach(
        sources: List<Source>,
        count: Int,
        atBatch: Int? = null,
        before: (Source) -> CallOutcome? = { null },
    ) {
        sources.forEach { source -> give(source, count, atBatch) { before(source) } }
    }

    /** Runs the work as one call of the Source, and records how many calls of the Source run at the same time. */
    fun <T> exclusive(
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

    /** True when `core` closed the sequence of batches of every Source. */
    fun allClosed(): Boolean = sequences.values.all { it.closed }

    /** A Commit hash of 40 hexadecimal digits that is distinct for each Source, batch and item. */
    private fun commit(
        source: Source,
        batch: Int,
        item: Int,
    ) = Commit.Key("%08x%032x".format(Locale.ROOT, source.id.value.hashCode(), batch * 2L + item))

    private fun items(
        source: Source,
        batch: Int,
    ) = listOf("${source.id.value}-$batch-0", "${source.id.value}-$batch-1")
}

/** Waits until the condition holds, and fails when the condition does not hold within the timeout. */
fun awaitUntil(
    timeout: Duration = Duration.ofSeconds(10),
    condition: () -> Boolean,
) {
    val deadline = System.nanoTime() + timeout.toNanos()
    while (!condition()) {
        check(System.nanoTime() < deadline) { "the condition did not hold within $timeout" }
        LockSupport.parkNanos(Duration.ofMillis(1).toNanos())
    }
}

/** Keeps the thread busy for the duration, without a sleep, whose shortest time on Windows is far longer than the duration. */
fun spin(duration: Duration) {
    val end = System.nanoTime() + duration.toNanos()
    while (System.nanoTime() < end) Thread.onSpinWait()
}
