package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import java.security.MessageDigest
import java.util.HexFormat

/**
 * The SHA-256 digest of a value, which the Fact identity holds instead of the value. [of] computes the digest; the
 * constructor takes the bytes of a digest, such as a store reads them.
 */
class ValueDigest(
    bytes: ByteArray
) {
    private val digest: ByteArray = bytes.copyOf()

    init {
        require(digest.size == DIGEST_BYTES) { "a value digest holds $DIGEST_BYTES bytes" }
    }

    fun toByteArray(): ByteArray = digest.copyOf()

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is ValueDigest && digest.contentEquals(other.digest)
    }

    override fun hashCode(): Int = digest.contentHashCode()

    override fun toString(): String = "ValueDigest(${HexFormat.of().formatHex(digest)})"

    companion object {
        private const val DIGEST_BYTES = 32

        // The type bytes of `recording.md`, section "Encoding a value for its digest". v1.0 freezes them, so each type
        // names its byte here and no byte comes from the order of the classes of `Value`.
        private const val TEXT: Byte = 0x01
        private const val NUMBER: Byte = 0x02
        private const val POINT_IN_TIME: Byte = 0x03
        private const val YES_OR_NO: Byte = 0x04
        private const val REFERENCE: Byte = 0x05
        private const val ABSENT: Byte = 0x06
        private const val YES: Byte = 0x01
        private const val NO: Byte = 0x00

        /** The digest of the value: SHA-256 over the type byte and the bytes of the value (`recording.md`, section "Encoding a value for its digest"). */
        fun of(value: Value): ValueDigest = ValueDigest(MessageDigest.getInstance("SHA-256").digest(encode(value)))

        private fun encode(value: Value): ByteArray =
            when (value) {
                is Value.Text -> byteArrayOf(TEXT) + utf8(value.value)
                is Value.Numeric -> byteArrayOf(NUMBER) + utf8(value.plainText)
                is Value.Timestamp -> byteArrayOf(POINT_IN_TIME) + utf8(value.value.toEpochMilli().toString())
                is Value.YesNo -> byteArrayOf(YES_OR_NO, if (value.value) YES else NO)
                is Value.Reference -> byteArrayOf(REFERENCE) + Iid.encodeParts(listOf(value.target.kind.name) + value.target.canonicalParts)
                Value.Absent -> byteArrayOf(ABSENT)
            }

        private fun utf8(text: String): ByteArray = text.toByteArray(Charsets.UTF_8)
    }
}
