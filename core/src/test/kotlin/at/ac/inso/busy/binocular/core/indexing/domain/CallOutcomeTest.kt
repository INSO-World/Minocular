package at.ac.inso.busy.binocular.core.indexing.domain

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class CallOutcomeTest {
    private val until = Instant.parse("2024-01-01T00:00:00Z")

    @Test
    fun `a throttled outcome holds the point in time to wait until`() {
        assertEquals(until, CallOutcome.Throttled(until).until)
    }

    @Test
    fun `the point in time of a throttled outcome is truncated to milliseconds`() {
        val outcome = CallOutcome.Throttled(Instant.parse("2024-01-01T00:00:00.123456Z"))
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), outcome.until)
    }

    @Test
    fun `a throttled outcome shows its point in time`() {
        assertEquals("Throttled(until=2024-01-01T00:00:00Z)", CallOutcome.Throttled(until).toString())
    }

    @Test
    fun `two throttled outcomes that differ only below the millisecond are equal with the same hash code`() {
        val one = CallOutcome.Throttled(Instant.parse("2024-01-01T00:00:00.123456Z"))
        val other = CallOutcome.Throttled(Instant.parse("2024-01-01T00:00:00.123999Z"))
        assertEquals(other, one)
        assertEquals(other.hashCode(), one.hashCode())
    }

    @Test
    fun `a throttled outcome of another point in time is unequal with a different hash code`() {
        val outcome = CallOutcome.Throttled(until)
        val other = CallOutcome.Throttled(Instant.parse("2024-01-01T00:01:00Z"))
        assertNotEquals(other, outcome)
        assertNotEquals(other.hashCode(), outcome.hashCode())
        assertNotEquals<Any>(outcome, "2024")
    }

    @Test
    fun `unauthorized and unavailable are outcomes beside themselves`() {
        assertEquals<CallOutcome>(CallOutcome.Unauthorized, CallOutcome.Unauthorized)
        assertEquals<CallOutcome>(CallOutcome.Unavailable, CallOutcome.Unavailable)
        assertNotEquals<CallOutcome>(CallOutcome.Unauthorized, CallOutcome.Unavailable)
        assertNotEquals<CallOutcome>(CallOutcome.Throttled(until), CallOutcome.Unauthorized)
        assertNotEquals<Any>(CallOutcome.Unavailable, "unavailable")
    }
}

class CallResultTest {
    private val outcome = CallOutcome.Unavailable

    @Test
    fun `a successful call holds its value`() {
        assertEquals("main", CallResult.Success("main").value)
    }

    @Test
    fun `a failed call holds its call outcome`() {
        assertEquals(outcome, CallResult.Failure(outcome).outcome)
    }

    @Test
    fun `a failure is a result of no value`() {
        val result: CallResult<String> = CallResult.Failure(CallOutcome.Throttled(Instant.parse("2024-01-01T00:00:00Z")))
        assertEquals(CallResult.Failure(CallOutcome.Throttled(Instant.parse("2024-01-01T00:00:00Z"))), result)
    }

    @Test
    fun `two results of the same value or outcome are equal with the same hash code`() {
        assertEquals(CallResult.Success("main"), CallResult.Success("main"))
        assertEquals(CallResult.Success("main").hashCode(), CallResult.Success("main").hashCode())
        assertEquals(CallResult.Failure(outcome), CallResult.Failure(outcome))
        assertEquals(CallResult.Failure(outcome).hashCode(), CallResult.Failure(outcome).hashCode())
    }

    @Test
    fun `results of another value or outcome are unequal`() {
        val success = CallResult.Success("main")
        assertNotEquals(CallResult.Success("dev"), success)
        assertNotEquals<CallResult<String>>(CallResult.Failure(outcome), success)
        assertNotEquals(CallResult.Failure(CallOutcome.Unauthorized), CallResult.Failure(outcome))
        assertNotEquals<Any>(success, "main")
    }
}
