package at.ac.inso.busy.binocular.core.indexing.application.usecase

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Collections
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.CoroutineContext

// The test doubles that the tests of the use cases of the domain area indexing share, other than the fakes of the outbound ports.
// The fakes of the outbound ports live in the test package `indexing.application.port.outbound`, and the builders of the test data
// in `IndexingTestData.kt` (`engineering-practices.md`, section "How to write a test", table "Home of shared test code").

/** A list that accepts calls from several threads in parallel. */
fun <T> concurrentList(): MutableList<T> = Collections.synchronizedList(mutableListOf())

/** A Clock that only the test moves forward (`core/README.md`, rule 5); each read returns the point in time of the last move. */
class MutableClock(
    start: Instant,
) : Clock() {
    private val now = AtomicReference(start)

    fun advance(duration: Duration) {
        now.updateAndGet { it.plus(duration) }
    }

    override fun instant(): Instant = now.get()

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId?): Clock = this
}

/**
 * A dispatcher that runs each coroutine on the delegate and records the Job of each coroutine in the order of its first step, so that
 * a test can cancel the coroutine of a run. `asCoroutineDispatcher()` returns the dispatcher of `asExecutor()` again.
 */
class JobRecordingDispatcher(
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
