package at.ac.inso.busy.binocular.core.indexing.domain

import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A sequence of batches that yields the result of one step for each batch, and records how many steps `core` took and whether
 * `core` closed the sequence. A step may wait, move the Clock or throw, as a Provider that answers slowly or fails does.
 */
class FakeBatches<T>(
    private val steps: Sequence<() -> CallResult<T>>,
) : BatchSequence<T> {
    constructor(steps: List<() -> CallResult<T>>) : this(steps.asSequence())

    @Volatile
    var closed = false
        private set

    /** Runs at each close: it may throw, as an adapter that cannot free its connection does. */
    @Volatile
    var onClose: () -> Unit = {}

    private val taken = AtomicInteger()

    /** The number of steps that `core` took, that is, the number of batches that `core` asked the sequence for. */
    val stepsTaken: Int get() = taken.get()

    override fun iterator(): Iterator<CallResult<T>> =
        steps
            .map {
                taken.incrementAndGet()
                it()
            }.iterator()

    override fun close() {
        closed = true
        onClose()
    }
}

/** Checks that `core` stopped the read of the sequence after the number of batches: `core` asked for no further batch and closed it. */
fun assertReadStoppedAfter(
    batches: Int,
    sequence: FakeBatches<*>,
) {
    assertEquals(batches, sequence.stepsTaken, "the number of batches that core asked the sequence for")
    assertTrue(sequence.closed, "core did not close the sequence")
}
