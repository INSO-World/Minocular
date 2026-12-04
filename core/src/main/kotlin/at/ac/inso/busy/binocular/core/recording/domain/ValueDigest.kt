package at.ac.inso.busy.binocular.core.recording.domain

import java.util.HexFormat

/**
 * The SHA-256 digest of a value, which the Fact identity holds instead of the value.
 * No code here computes a digest.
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
    }
}
