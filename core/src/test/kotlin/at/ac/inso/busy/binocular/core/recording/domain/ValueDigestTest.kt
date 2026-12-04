package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ValueDigestTest {
    private fun bytes(value: Int) = ByteArray(32) { value.toByte() }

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
