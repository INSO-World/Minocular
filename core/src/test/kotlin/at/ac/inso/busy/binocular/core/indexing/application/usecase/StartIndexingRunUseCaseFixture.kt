package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeCiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeFactLog
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeVcsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.concurrentList
import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.SourceKindProgress
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.aBatchSequence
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import java.time.Duration
import java.time.Instant
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.LockSupport
import kotlinx.coroutines.test.runTest as runCoroutineTest

/**
 * The Project P, its Sources, the Clock, the fakes of the ports and the steps that the test classes of `StartIndexingRunUseCase`
 * share (`engineering-practices.md`, section "How to write a test", rule T25). Each test class holds one fixture as a private
 * property, so JUnit gives each test a fixture of its own (rule T27). A test on one thread runs its body with [runTest] on the
 * `StandardTestDispatcher` of the fixture; a test on several threads starts the Indexing Run with [runToEnd] (`core/README.md`,
 * rule 9).
 *
 * @param clockStart the point in time of the Clock when the test starts.
 * @param storeRejectsAnInterruptedRun true when the FakeFactLog throws at each append once a later begin has marked R7 Interrupted
 * (ADR 0002, amendment "lost Run lease"); false when the FakeFactLog accepts each append, so that only `core` stops the appends.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StartIndexingRunUseCaseFixture(
    clockStart: Instant = Instant.parse("2026-12-04T10:00:00Z"),
    storeRejectsAnInterruptedRun: Boolean = false,
) {
    val projectId = ProjectId("P")
    val runId = IndexingRunId("R7")
    val allKinds = SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI))
    val vcsOnly = SelectedSourceKinds(setOf(SourceKind.VCS))
    val itsOnly = SelectedSourceKinds(setOf(SourceKind.ITS))
    val vcsAndIts = SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS))

    // The start order of the four Sources is backend-git, app-issues, web-issues and pipelines (`indexing.md`, section "Reading the
    // Sources", rule 1).
    val backendGit = aSource("backend-git", SourceKind.VCS)
    val appIssues = aSource("app-issues", SourceKind.ITS)
    val webIssues = aSource("web-issues", SourceKind.ITS)
    val pipelines = aSource("pipelines", SourceKind.CI)
    val four = listOf(backendGit, appIssues, webIssues, pipelines)

    val main = Branch.Key(backendGit.id, "main")
    val commitA = Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")
    val commitB = Commit.Key("9fceb02d0ae598e95dc970b74767f19372d61af8")
    val commitC = Commit.Key("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391")

    val clock = MutableClock(clockStart)
    val calls = concurrentList<String>()
    val registry = FakeRunRegistry(calls, clock).also { it.runId = runId }
    val factLog = FakeFactLog(calls) { !(storeRejectsAnInterruptedRun && registry.interrupted) }
    val vcs = FakeVcsSource(calls)
    val its = FakeItsSource(calls)
    val ci = FakeCiSource(calls)
    val providers = TestProviders(vcs, its, ci)

    // The Project configuration lists the four Sources in an order other than the start order.
    val catalog = FakeProjectCatalog(aProject(listOf(webIssues, backendGit, pipelines, appIssues)))

    val dispatcher = StandardTestDispatcher()
    val useCase = useCaseOn(dispatcher.asExecutor())

    // Records a Cancellation, as a second process does.
    val cancel = CancelIndexingRunUseCase(registry, clock)
    private val thrownOnPurpose = ConcurrentHashMap.newKeySet<Throwable>()

    /** A StartIndexingRunUseCase on the fakes of the fixture that runs its coroutines on the Executor. */
    fun useCaseOn(executor: Executor) = StartIndexingRunUseCase(catalog, registry, factLog, vcs, its, ci, clock, executor)

    /** Runs the body of a test as one coroutine on [dispatcher] (`core/README.md`, rule 9). */
    fun runTest(body: suspend StartIndexingRunUseCaseFixture.() -> Unit): TestResult =
        runCoroutineTest(dispatcher) { body(this@StartIndexingRunUseCaseFixture) }

    /** Runs every coroutine on [dispatcher] until no coroutine has a step left. */
    fun advanceUntilIdle() = dispatcher.scheduler.advanceUntilIdle()

    /**
     * Starts an Indexing Run of Project P with the use case, [useCase] when no use case is given, and runs it on [dispatcher] until no
     * coroutine has a step left.
     */
    fun startAndRun(
        kinds: SelectedSourceKinds = allKinds,
        window: IndexWindow? = null,
        useCase: StartIndexingRunUseCase = this.useCase,
    ): RunStart {
        val start = useCase.start(projectId, kinds, RunMode.FULL, window, null)
        advanceUntilIdle()
        return start
    }

    /** Configures the Project and starts an Indexing Run of every Source kind on the Executor; the begin must start Indexing Run R7. */
    fun start(
        executor: Executor,
        project: Project,
    ) {
        catalog.configured = listOf(project)
        val start = useCaseOn(executor).start(projectId, SelectedSourceKinds(SourceKind.entries.toSet()), RunMode.FULL, null, null)
        check(start == RunStart.Started(runId, IndexWindow.AllHistory)) { "the begin answered $start" }
    }

    /**
     * Runs an Indexing Run of the Project on the threads until no task is left, and closes the threads. Returns the exceptions that
     * reached the uncaught-exception handler of a thread, and fails as [assertEachExceptionThrownOnPurpose] does.
     */
    fun TestThreads.runToEnd(project: Project): List<Throwable> =
        use {
            start(it, project)
            it.awaitIdle()
            it.uncaught.toList()
        }.also(::assertEachExceptionThrownOnPurpose)

    /** Marks the exception as one that a step of the test throws on purpose, and returns the exception. */
    fun <T : Throwable> onPurpose(failure: T): T = failure.also { thrownOnPurpose += it }

    /**
     * Fails when an exception that no step marked with [onPurpose] reached the uncaught-exception handler of a thread, also as an
     * exception that is attached to an uncaught exception as suppressed. A guard that fails inside a fake, such as a `check` of a
     * latch, throws into `core`, and `core` ends the Indexing Run and throws the exception again (ADR 0007, row 3). A test that asserts
     * that something does not happen would then pass without the case that its name states.
     */
    fun assertEachExceptionThrownOnPurpose(uncaught: List<Throwable>) {
        val unexpected =
            (uncaught + uncaught.flatMap { it.suppressed.asList() })
                .filter { it !in thrownOnPurpose && it.javaClass.name != COROUTINE_DIAGNOSTIC }
        if (unexpected.isNotEmpty()) {
            throw AssertionError("an exception that no step throws on purpose reached the uncaught-exception handler", unexpected.first())
                .apply { unexpected.drop(1).forEach(::addSuppressed) }
        }
    }

    /** Configures Project P with the Sources, in the order of the arguments. */
    fun givenProject(vararg sources: Source) {
        catalog.configured = listOf(aProject(sources.toList()))
    }

    /** backend-git holds the one Ref main, with the head commitB. */
    fun givenOneRef() {
        vcs.refs[backendGit.id] = CallResult.Success(listOf(RefHead(main, commitB)))
    }

    /**
     * backend-git holds the one Ref main, with the head commitB, and the Walk of main answers one batch for each of the Commits, in the
     * order of the list. Returns the Walk. Kotlin forbids a vararg of the value class `Commit.Key`, so the step takes a list.
     */
    fun givenMainWalks(commits: List<Commit.Key>): FakeBatches<VcsBatch> {
        givenOneRef()
        val walk = aBatchSequence(*commits.map { aVcsBatch(backendGit, listOf(it)) }.toTypedArray())
        vcs.walks[main] = walk
        return walk
    }

    /**
     * web-issues answers one batch for each of the Issues, in the order of the arguments, and no batch when no Issue is given. Returns
     * the sequence of batches.
     */
    fun givenWebIssuesHolds(vararg issues: String): FakeBatches<ItemBatch> {
        val sequence = aBatchSequence(*issues.map { anItemBatch(webIssues, items = listOf(it)) }.toTypedArray())
        its.sequences[webIssues.id] = sequence
        return sequence
    }

    /** Each of the four Sources answers one batch with one item. */
    fun givenEachSourceHoldsOneItem() {
        givenOneRef()
        vcs.walks[main] = aBatchSequence(aVcsBatch(backendGit, listOf(commitB)))
        its.sequences[webIssues.id] = aBatchSequence(anItemBatch(webIssues, items = listOf("#1")))
        its.sequences[appIssues.id] = aBatchSequence(anItemBatch(appIssues, items = listOf("#2")))
        ci.sequences[pipelines.id] = aBatchSequence(anItemBatch(pipelines, EntityKind.PIPELINE_RUN, listOf("101")))
    }

    /**
     * A later begin of another Indexing Run takes Project P: the Clock moves 3 min, past the end of the Run lease of R7, and the later
     * begin marks R7 Interrupted (ADR 0002, amendment "lost Run lease"). No update of the run snapshot renews the Run lease between the
     * move of the Clock and the later begin, also on several threads.
     */
    fun laterBeginTakesTheProject() {
        check(registry.laterBegin { clock.advance(Duration.ofMinutes(3)) }) { "the Run lease of R7 had not expired" }
    }

    /** Records a Cancellation of R7; the Cancellation must reach the active Indexing Run. */
    fun cancelRun() {
        check(cancel.cancel(runId) == CancelResult.Cancelling) { "the Cancellation did not reach Indexing Run ${runId.value}" }
    }

    /** The calls that read a Source: each Walk and each read of an ITS Source or a CI Source. */
    fun reads() = calls.filter { it.startsWith("read ") || it.startsWith("walk ") }

    /** The progress of the Source kind in the run snapshot. */
    fun RunSnapshot.kind(kind: SourceKind): SourceKindProgress = kinds.single { it.kind == kind }

    companion object {
        /**
         * The class of the exception that kotlinx-coroutines attaches as suppressed to each exception that it hands to an
         * uncaught-exception handler. The class is internal, so the fixture compares its name.
         */
        private const val COROUTINE_DIAGNOSTIC = "kotlinx.coroutines.internal.DiagnosticCoroutineContextException"

        /** The Index windows that a begin may answer, for a `@MethodSource`: all history, a Range without an end, a Range with an end. */
        @JvmStatic
        fun indexWindows(): List<IndexWindow> =
            listOf(
                IndexWindow.AllHistory,
                IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), null),
                IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), Instant.parse("2025-01-01T00:00:00Z")),
            )
    }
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
