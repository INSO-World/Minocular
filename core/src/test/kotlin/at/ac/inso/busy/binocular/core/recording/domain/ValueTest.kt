package at.ac.inso.busy.binocular.core.recording.domain

import java.math.BigDecimal
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ValueTest {
    @Test
    fun `the absent value is not the empty string`() {
        assertNotEquals<Value>(Value.Absent, Value.Text(""))
    }

    @Test
    fun `a numeric holds one number without trailing zeros`() {
        val five = Value.Numeric(BigDecimal("5.0"))
        assertEquals(Value.Numeric(BigDecimal("5")), five)
        // Typed ==, so the coverage of the equals mutant is found by PIT's static analysis.
        assertTrue(Value.Numeric(BigDecimal("5")) == five)
        assertEquals(Value.Numeric(BigDecimal("5")).hashCode(), five.hashCode())
        assertEquals(BigDecimal("5"), five.value)
        assertNotEquals(Value.Numeric(BigDecimal("6")), five)
        assertNotEquals(Value.Numeric(BigDecimal("6")).hashCode(), five.hashCode())
        assertNotEquals<Any>(five, "5")
    }

    @Test
    fun `a text and a yes-no value hold what they are given`() {
        assertEquals("x", Value.Text("x").value)
        assertEquals(Value.Text("x"), Value.Text("x"))
        assertEquals(Value.Text("x").hashCode(), Value.Text("x").hashCode())
        assertNotEquals(Value.Text("x"), Value.Text("y"))
        assertTrue(Value.YesNo(true).value)
        assertFalse(Value.YesNo(false).value)
        assertEquals(Value.YesNo(true), Value.YesNo(true))
        assertNotEquals(Value.YesNo(true), Value.YesNo(false))
    }

    @Test
    fun `a timestamp equals its twin and nothing else`() {
        val epoch = Value.Timestamp(Instant.EPOCH)
        assertEquals(epoch, Value.Timestamp(Instant.EPOCH))
        assertTrue(epoch == Value.Timestamp(Instant.EPOCH))
        assertEquals(epoch.hashCode(), Value.Timestamp(Instant.EPOCH).hashCode())
        assertNotEquals(epoch, Value.Timestamp(Instant.EPOCH.plusMillis(1)))
        assertNotEquals<Any>(epoch, "epoch")
    }

    @Test
    fun `the plain text of a numeric is never exponential and keeps trailing zeros of the integer part`() {
        // stripTrailingZeros turns 50 into 5E+1; the digest text of `recording.md` must stay `50`.
        assertEquals("50", Value.Numeric(BigDecimal("50.0")).plainText)
        assertEquals("5", Value.Numeric(BigDecimal("5.0")).plainText)
        assertEquals("-4", Value.Numeric(BigDecimal("-4.0")).plainText)
        assertEquals("0", Value.Numeric(BigDecimal("0.00")).plainText)
    }

    @Test
    fun `a timestamp is truncated to milliseconds`() {
        val truncated = Value.Timestamp(Instant.parse("2026-11-02T07:00:00.123Z"))
        val earlier = Value.Timestamp(Instant.parse("2026-11-02T07:00:00.123456Z"))
        val later = Value.Timestamp(Instant.parse("2026-11-02T07:00:00.123999Z"))
        assertEquals(Instant.parse("2026-11-02T07:00:00.123Z"), earlier.value)
        assertEquals(earlier, truncated)
        assertEquals(earlier.hashCode(), truncated.hashCode())
        assertEquals(later, earlier)
        assertEquals(later.hashCode(), earlier.hashCode())
        val oneMillisecondLater = Value.Timestamp(Instant.parse("2026-11-02T07:00:00.124Z"))
        assertNotEquals(oneMillisecondLater, truncated)
        assertNotEquals(oneMillisecondLater.hashCode(), truncated.hashCode())
        assertNotEquals<Any>(truncated, "2026-11-02T07:00:00.123Z")
    }

    @Test
    fun `a text with a lone half of a utf-16 character pair is rejected`() {
        // Such a text has no UTF-8 bytes, so its digest would collide with the text "?" (`recording.md`, section
        // "Encoding a value for its digest").
        listOf("\uD83D", "\uDE00", "a\uD83Db", "\uDE00\uD83D", "\uD83D\uD83D").forEach { text ->
            assertFailsWith<IllegalArgumentException> { Value.Text(text) }
        }
    }

    @Test
    fun `a text with a whole utf-16 character pair is accepted`() {
        assertEquals("\uD83D\uDE00", Value.Text("\uD83D\uDE00").value)
    }

    @Test
    fun `the text of a numeric and of a timestamp names the value`() {
        assertEquals("Numeric(value=5)", Value.Numeric(BigDecimal("5.0")).toString())
        assertEquals(
            "Timestamp(value=2026-11-02T07:00:00.123Z)",
            Value.Timestamp(Instant.parse("2026-11-02T07:00:00.123456Z")).toString(),
        )
    }
}
