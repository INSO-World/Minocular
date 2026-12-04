package at.ac.inso.busy.binocular.core.recording.domain

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class TimeRangeTest {
    private val from = Instant.parse("2026-11-01T00:00:00Z")

    private val until = Instant.parse("2026-11-08T00:00:00Z")

    @Test
    fun `both ends are truncated to milliseconds`() {
        val range = TimeRange(Instant.parse("2026-11-01T00:00:00.123456Z"), Instant.parse("2026-11-08T00:00:00.999999Z"))
        assertEquals(Instant.parse("2026-11-01T00:00:00.123Z"), range.from)
        assertEquals(Instant.parse("2026-11-08T00:00:00.999Z"), range.until)
    }

    @Test
    fun `a range that starts at its end is rejected`() {
        assertFailsWith<IllegalArgumentException> { TimeRange(from, from) }
    }

    @Test
    fun `a range whose ends differ only below the millisecond is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            TimeRange(Instant.parse("2026-11-01T00:00:00.123456Z"), Instant.parse("2026-11-01T00:00:00.123999Z"))
        }
    }

    @Test
    fun `a range that starts after its end is rejected`() {
        assertFailsWith<IllegalArgumentException> { TimeRange(until, from) }
    }

    @Test
    fun `two ranges with both ends equal are equal with the same hash code`() {
        val other = TimeRange(Instant.parse("2026-11-01T00:00:00.000123Z"), until)
        assertEquals(other, TimeRange(from, until))
        assertEquals(other.hashCode(), TimeRange(from, until).hashCode())
    }

    @Test
    fun `a range that differs in one end is unequal with a different hash code`() {
        val base = TimeRange(from, until)
        val otherFrom = TimeRange(Instant.parse("2026-11-02T00:00:00Z"), until)
        val otherUntil = TimeRange(from, Instant.parse("2026-11-09T00:00:00Z"))
        assertNotEquals(otherFrom, base)
        assertNotEquals(otherFrom.hashCode(), base.hashCode())
        assertNotEquals(otherUntil, base)
        assertNotEquals(otherUntil.hashCode(), base.hashCode())
    }

    @Test
    fun `a range is unequal to a string`() {
        assertNotEquals<Any>(TimeRange(from, until), "2026-11")
    }

    @Test
    fun `the text of a range names both ends`() {
        assertEquals(
            "TimeRange(from=2026-11-01T00:00:00Z, until=2026-11-08T00:00:00Z)",
            TimeRange(from, until).toString(),
        )
    }
}
