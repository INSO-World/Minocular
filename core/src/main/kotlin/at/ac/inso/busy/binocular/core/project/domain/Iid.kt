package at.ac.inso.busy.binocular.core.project.domain

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID

/**
 * The id of one entity or one Project in Binocular, unique across every Project (`CONTEXT.md`, Iid): a UUID of
 * version 8 whose first 48 bits are the Project prefix (ADR 0008, decision 4). Never the GitLab `iid`.
 * The constructor is private, so only the derivation of ADR 0008 creates an iid.
 */
@JvmInline
value class Iid private constructor(
    val value: UUID,
) {
    /** The iid of the Project of the entity: the Project prefix of this iid, with every other free bit 0. */
    val project: Iid get() = projectIid(value.mostSignificantBits ushr PREFIX_SHIFT)

    companion object {
        private const val PREFIX_SHIFT = 16
        private const val PREFIX_BYTES = 6
        private const val BYTE_MASK = 0xFFL
        private const val VERSION_8 = 0x8000L
        private const val HASH_BITS_52_TO_63 = 0x0FFFL
        private const val HASH_BITS_66_TO_127 = 0x3FFF_FFFF_FFFF_FFFFL
        private const val VARIANT_10 = Long.MIN_VALUE

        /** The iid of the Project. */
        fun of(project: ProjectId): Iid = projectIid(prefix(project))

        /**
         * The iid of the entity of the kind with the parts of its key in the Project. The class `Entity` of the domain
         * area `recording` calls this function with the name of the `EntityKind` and `EntityKey.canonicalParts`.
         */
        internal fun of(
            project: ProjectId,
            kind: String,
            keyParts: List<String>,
        ): Iid {
            val hash = ByteBuffer.wrap(sha256(listOf("entity", project.value, kind) + keyParts))
            val high = (prefix(project) shl PREFIX_SHIFT) or VERSION_8 or (hash.getLong(0) and HASH_BITS_52_TO_63)
            val low = (hash.getLong(Long.SIZE_BYTES) and HASH_BITS_66_TO_127) or VARIANT_10
            return Iid(UUID(high, low))
        }

        private fun projectIid(prefix: Long) = Iid(UUID((prefix shl PREFIX_SHIFT) or VERSION_8, VARIANT_10))

        private fun prefix(project: ProjectId): Long =
            sha256(listOf("project", project.value))
                .take(PREFIX_BYTES)
                .fold(0L) { prefix, byte -> (prefix shl Byte.SIZE_BITS) or (byte.toLong() and BYTE_MASK) }

        /** SHA-256 of the parts in the encoding of [encodeParts]. */
        internal fun sha256(parts: List<String>): ByteArray = MessageDigest.getInstance("SHA-256").digest(encodeParts(parts))

        /**
         * The parts, each part as the length of its UTF-8 bytes in 4 bytes, big-endian, followed by the bytes (ADR 0008,
         * decision 4). The value digest of a Reference uses the encoding too (`recording.md`, section "Encoding a value
         * for its digest"). A part that holds a lone half of a UTF-16 character pair has no UTF-8 bytes and is rejected.
         */
        internal fun encodeParts(parts: List<String>): ByteArray {
            val encoded = ByteArrayOutputStream()
            parts.forEach { part ->
                require(Charsets.UTF_8.newEncoder().canEncode(part)) { "a part of a key holds a lone half of a UTF-16 character pair" }
                val bytes = part.toByteArray(Charsets.UTF_8)
                encoded.write(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(bytes.size).array())
                encoded.write(bytes)
            }
            return encoded.toByteArray()
        }
    }
}
