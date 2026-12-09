package at.ac.inso.busy.binocular.core.recording.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

/**
 * The fixed digests freeze the encoding of `recording.md`, section "Encoding a value for its digest" (constraint C13),
 * so a change of the encoding fails the build. They come from this Python implementation of the section, which
 * shares no code with `ValueDigest`:
 *
 * ```python
 * import hashlib, struct
 * from datetime import datetime, timedelta, timezone
 *
 * def parts(*ps):
 *     return b"".join(struct.pack(">I", len(p.encode())) + p.encode() for p in ps)
 *
 * def digest(type_byte, body=b""):
 *     return hashlib.sha256(bytes([type_byte]) + body).hexdigest()
 *
 * def millis(*t):
 *     return (datetime(*t, tzinfo=timezone.utc) - datetime(1970, 1, 1, tzinfo=timezone.utc)) // timedelta(milliseconds=1)
 *
 * text = lambda s: digest(0x01, s.encode())
 * number = lambda s: digest(0x02, s.encode())
 * point_in_time = lambda ms: digest(0x03, str(ms).encode())
 * yes_no = lambda b: digest(0x04, bytes([0x01 if b else 0x00]))
 * reference = lambda kind, *key: digest(0x05, parts(kind, *key))
 * absent = lambda: digest(0x06)
 *
 * print(text("In Progress"), text(""), text("\u00e9"), text("e\u0301"))
 * print(text(chr(0x1F600)))
 * print(number("5"), number("50"), number("-4"), number("0.5"))
 * print(point_in_time(millis(2026, 11, 2, 7)), point_in_time(millis(1969, 12, 31, 23, 59, 59, 999000)))
 * print(yes_no(True), yes_no(False))
 * print(reference("COMMIT", "abc123"), reference("ISSUE", "github-its", "#12"), absent())
 * ```
 */
class ValueDigestTest {
    private fun bytes(value: Int) = ByteArray(32) { value.toByte() }

    private fun hex(value: Value) = HexFormat.of().formatHex(ValueDigest.of(value).toByteArray())

    /** A key of any kind with any parts, as a Reference needs one; `TestKey` holds only one part. */
    private data class PartsKey(
        override val kind: EntityKind,
        override val canonicalParts: List<String>,
    ) : EntityKey

    @Test
    fun `the digest of a text is sha-256 over the type byte 01 and the utf-8 bytes of the text`() {
        assertEquals("5bc432109702547acaf94e3fccd74ab776fe3701efddd3ec6ea579498ec38823", hex(Value.Text("In Progress")))
        assertEquals("4bf5122f344554c53bde2ebb8cd2b7e3d1600ad631c385a5d7cce23c7785459a", hex(Value.Text("")))
    }

    @Test
    fun `the digest of a text is not normalised`() {
        assertEquals("c9acd1a507da6bc057b2d6a5e5e029d06bca4f4787c977c95510c1900d046da0", hex(Value.Text("\u00e9")))
        assertEquals("300028df8b7d6aba762a28890187dad268803af4498bca2e791d73c7cba0e7f5", hex(Value.Text("e\u0301")))
    }

    @Test
    fun `the digest of a number is sha-256 over the type byte 02 and the plain decimal text`() {
        assertEquals("b2ff0330fd28597fbbc754107c8d0c5f412e78fa937c031afdf15bad6754f283", hex(Value.Numeric(BigDecimal("5"))))
        assertEquals("889d4eac4006d571ac4cd827cea05b38c2a8aba4ef2b84bec0380e989d01213f", hex(Value.Numeric(BigDecimal("50.0"))))
        assertEquals("7a3ebe02f6ea642936781ee3bd3f5267eb4b4412c12acfff99696b24217a0716", hex(Value.Numeric(BigDecimal("-4.0"))))
        assertEquals("a645179b8d4012cdd3390e4dd606a02fd578cc9c4337221f0a562e09e4d7f9fc", hex(Value.Numeric(BigDecimal("0.50"))))
    }

    @Test
    fun `the digest of a text with a utf-16 character pair holds the four utf-8 bytes of the code point`() {
        assertEquals("2ea6f235add53242536c730c114cc45af32aaf2f897d6474e062ef6aaaf6ba1f", hex(Value.Text("\uD83D\uDE00")))
    }

    @Test
    fun `the numbers 5 and 5_0 yield one digest`() {
        assertEquals(ValueDigest.of(Value.Numeric(BigDecimal("5"))), ValueDigest.of(Value.Numeric(BigDecimal("5.0"))))
    }

    @Test
    fun `the digest of a point in time is sha-256 over the type byte 03 and the milliseconds since 1970 as decimal text`() {
        val sevenOClock = "2d3ce0ef3c08487cbb7ef4daa3f6a283af4348d9897365ed92dd8ec1aea000c2"
        assertEquals(sevenOClock, hex(Value.Timestamp(Instant.parse("2026-11-02T07:00:00.000Z"))))
        assertEquals(
            "ce00b81beaeb1a1be0f1c1fbaea0d63cb88b4451b92c099fa9329fc267dc1423",
            hex(Value.Timestamp(Instant.parse("1969-12-31T23:59:59.999Z"))),
        )
    }

    @Test
    fun `the digest of yes or no is sha-256 over the type byte 04 and the byte 01 or 00`() {
        assertEquals("38b8bc5c86db41a80615b2f4694fc754cccffb95e8933d5b376021feab83cea3", hex(Value.YesNo(true)))
        assertEquals("c0ba8a33ac67f44abff5984dfbb6f56c46b880ac2b86e1f23e7fa9c402c53ae7", hex(Value.YesNo(false)))
    }

    @Test
    fun `the digest of a reference is sha-256 over the type byte 05 and the length-prefixed kind and key parts`() {
        assertEquals(
            "81e6affdb1fc08b8df812b43c6aaf1e53bfb09a9926ab64298e111306c21bcce",
            hex(Value.Reference(TestKey(EntityKind.COMMIT, "abc123"))),
        )
        assertEquals(
            "dd696a0b524656f2a66d2dd68bf0661ec5fa5a4fd6533b2ca5c1e4076c47ea7c",
            hex(Value.Reference(PartsKey(EntityKind.ISSUE, listOf("github-its", "#12")))),
        )
    }

    @Test
    fun `the digest of the absent value is sha-256 over the type byte 06 alone`() {
        assertEquals("67586e98fad27da0b9968bc039a1ef34c939b9b8e523a8bef89d478608c5ecf6", hex(Value.Absent))
    }

    @Test
    fun `the empty text and the absent value yield two digests`() {
        assertNotEquals(ValueDigest.of(Value.Text("")), ValueDigest.of(Value.Absent))
    }

    @Test
    fun `the text 5 and the number 5 yield two digests`() {
        assertNotEquals(ValueDigest.of(Value.Text("5")), ValueDigest.of(Value.Numeric(BigDecimal("5"))))
    }

    @Test
    fun `a digest of 31 or 33 bytes is rejected`() {
        assertFailsWith<IllegalArgumentException> { ValueDigest(ByteArray(31)) }
        assertFailsWith<IllegalArgumentException> { ValueDigest(ByteArray(33)) }
    }

    @Test
    fun `two digests of the same content are equal with the same hash code`() {
        assertEquals(ValueDigest(bytes(2)), ValueDigest(bytes(2)))
        assertEquals(ValueDigest(bytes(2)).hashCode(), ValueDigest(bytes(2)).hashCode())
    }

    @Test
    fun `two digests of different content are unequal`() {
        assertNotEquals(ValueDigest(bytes(2)), ValueDigest(bytes(3)))
        assertNotEquals(ValueDigest(bytes(2)).hashCode(), ValueDigest(bytes(3)).hashCode())
        assertNotEquals<Any>(ValueDigest(bytes(2)), "digest")
    }

    @Test
    fun `a digest copies its bytes in and out`() {
        val source = bytes(2)
        val digest = ValueDigest(source)
        source[0] = 9
        assertContentEquals(bytes(2), digest.toByteArray())
        assertEquals(ValueDigest(bytes(2)), digest)
        digest.toByteArray()[0] = 9
        assertContentEquals(bytes(2), digest.toByteArray())
        assertEquals(ValueDigest(bytes(2)), digest)
    }

    @Test
    fun `the text of a digest is its bytes in hexadecimal`() {
        assertEquals("ValueDigest(${"ab".repeat(32)})", ValueDigest(bytes(0xab)).toString())
    }
}
