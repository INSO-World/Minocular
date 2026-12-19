package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.sourceId
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.aProject
import at.ac.inso.busy.binocular.core.project.domain.aSource
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Timeout
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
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
    private val fixture = StartIndexingRunUseCaseFixture()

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

    @Test
    @Timeout(60)
    fun `on 4 threads, the 4 Sources of an Indexing Run read at the same time`() =
        with(fixture) {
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
    fun `on 4 threads, the 4 Sources of an Indexing Run append at the same time`() =
        with(fixture) {
            providers.giveEach(four, 2)
            givenTheFirstAppendsOfTheSourcesMeet(four)

            TestThreads(4).runToEnd(aProject(four))

            assertEquals(4, factLog.maxParallelAppends.get())
        }

    @Test
    @Timeout(60)
    fun `on 1 thread, the Sources of an Indexing Run take turns after each batch`() =
        with(fixture) {
            providers.giveEach(four, 3)

            TestThreads(1).runToEnd(aProject(four))

            // Three rounds of one batch of each Source in the start order, then the Checkpoint of the Ref main of backend-git.
            val round = four.map { it.id }
            assertEquals(round + round + round + backendGit.id, factLog.appended.map { it.sourceId() })
        }

    @Test
    @Timeout(60)
    fun `on 8 threads, the Run summary counts each item of each Source once`() =
        with(fixture) {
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
    fun `on 8 threads, the last run snapshot counts each item of each Source kind once`() =
        with(fixture) {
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
    fun `on 8 threads, the items read of a Source kind never go down from one update of the run snapshot to the next`() =
        with(fixture) {
            givenTheEightSourcesHold25BatchesEach()

            TestThreads(8).runToEnd(aProject(eight.reversed()))

            val itemsRead = SourceKind.entries.associateWith { kind -> registry.snapshots.map { it.kind(kind).itemsRead } }
            assertEquals(itemsRead.mapValues { it.value.sorted() }, itemsRead)
        }

    @Test
    @Timeout(60)
    fun `on 8 threads, an Indexing Run sends its updates of the run snapshot one at a time`() =
        with(fixture) {
            givenTheEightSourcesHold25BatchesEach()

            TestThreads(8).runToEnd(aProject(eight.reversed()))

            assertEquals(1, registry.maxParallelUpdates.get())
        }

    @Test
    @Timeout(60)
    fun `on 8 threads, an Indexing Run calls the ports of a Source one at a time`() =
        with(fixture) {
            givenTheEightSourcesHold25BatchesEach()

            TestThreads(8).runToEnd(aProject(eight.reversed()))

            assertEquals(1, providers.maxBusy.get())
        }

    @Test
    @Timeout(60)
    fun `when the Executor rejects the start of one Source, the Indexing Run ends as Failed with the rejection as the reason`() =
        with(fixture) {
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
    fun `when the Executor rejects the start of one Source, the Indexing Run stops each other Source`() =
        with(fixture) {
            // backend-git holds more batches than it can read before the Indexing Run stops it.
            providers.give(backendGit, 1_000_000)
            providers.give(webIssues, 1)

            runWithRejections(aProject(listOf(backendGit, webIssues))) { task -> task == 3 }

            assertTrue(factLog.appends(backendGit.id) < 1_000_000, "backend-git stored all its batches")
        }

    @Test
    @Timeout(60)
    fun `when the Executor rejects the start of one Source, the Run summary names each selected Source kind as not read`() =
        with(fixture) {
            providers.give(backendGit, 1_000_000)
            providers.give(webIssues, 1)

            runWithRejections(aProject(listOf(backendGit, webIssues))) { task -> task == 3 }

            assertEquals(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI), registry.summaries.single().kindsNotRead)
        }

    @Test
    @Timeout(60)
    fun `when the Executor shuts down before the Sources start, the Indexing Run finishes nothing`() =
        with(fixture) {
            // The Executor rejects the start of web-issues and then the next step of the Indexing Run, which cancels the coroutine of the
            // Indexing Run.
            providers.give(webIssues, 1)

            runWithRejections(aProject(listOf(webIssues))) { task -> task > 1 }

            assertTrue("finish" !in calls)
        }

    @Test
    @Timeout(60)
    fun `when the Executor shuts down before the Sources start, no Source reads`() =
        with(fixture) {
            providers.give(webIssues, 1)

            runWithRejections(aProject(listOf(webIssues))) { task -> task > 1 }

            assertEquals(0, providers.sequences.getValue(webIssues.id).stepsTaken)
        }

    @Test
    @Timeout(60)
    fun `when a port throws while the Executor shuts down, the exception of the port is the reason of the failure`() =
        with(fixture) {
            // ADR 0007, row 3. The Executor shuts down during the append that throws, so it rejects the next step of the Indexing Run.
            val shutDown = AtomicBoolean()
            providers.give(webIssues, 3)
            factLog.beforeAppend(1) {
                shutDown.set(true)
                throw onPurpose(IllegalStateException("disk full"))
            }

            runWithRejections(aProject(listOf(webIssues))) { shutDown.get() }

            val summary = registry.summaries.single()
            assertEquals(RunEnd.FAILED, summary.end)
            assertEquals("java.lang.IllegalStateException: disk full", summary.failureReason)
        }

    /**
     * Runs the Project on 1 thread, with an Executor that rejects each task for which the function returns true, and waits until the
     * coroutine of the run has ended. kotlinx-coroutines ends a rejected coroutine on a thread of its own, so the TestThreads do not
     * know when the run has ended. The function receives the number of the task: task 1 starts the run, and the next tasks start the
     * Sources in the start order. On 1 thread, no Source reads before the run has handed over the start of every Source. Fails as
     * [StartIndexingRunUseCaseFixture.assertEachExceptionThrownOnPurpose] does.
     */
    private fun StartIndexingRunUseCaseFixture.runWithRejections(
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
            assertEachExceptionThrownOnPurpose(threads.uncaught.toList())
        }
    }

    /** The first append of each of the Sources waits until the first append of every one of the Sources has begun, for at most 10 s. */
    private fun StartIndexingRunUseCaseFixture.givenTheFirstAppendsOfTheSourcesMeet(sources: List<Source>) {
        val appending = CountDownLatch(sources.size)
        sources.forEach { source ->
            factLog.beforeAppend(1, source.id) {
                appending.countDown()
                check(appending.await(10, TimeUnit.SECONDS)) { "the ${sources.size} Sources did not append at the same time" }
            }
        }
    }

    /** Each of the 8 Sources holds 25 batches. Each call of a port for a Source records how many calls of the Source run at once. */
    private fun StartIndexingRunUseCaseFixture.givenTheEightSourcesHold25BatchesEach() {
        providers.giveEach(eight, 25) { source -> providers.exclusive(source.id) { null } }
        factLog.onAppend = { batch -> providers.exclusive(checkNotNull(batch.sourceId())) { } }
        // A slow store widens the time in which two updates of the run snapshot could overlap.
        registry.onUpdate = { spin(Duration.ofNanos(200_000)) }
    }
}
