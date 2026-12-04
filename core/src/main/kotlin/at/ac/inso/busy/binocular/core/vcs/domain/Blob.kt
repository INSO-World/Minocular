package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * The content of a file at one or more Commits (`CONTEXT.md`, Blob), as `VcsSource` reads the content in a batch.
 */
class Blob(
    override val project: ProjectId,
    override val key: Key,
    content: ByteArray,
) : Entity<Blob.Key>() {
    private val bytes: ByteArray = content.copyOf()

    fun content(): ByteArray = bytes.copyOf()

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is Blob && project == other.project && key == other.key && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = 31 * key.hashCode() + bytes.contentHashCode()

    /** The key of a Blob: the hash that git computes from the content. */
    @JvmInline
    value class Key private constructor(
        val hash: String,
    ) : EntityKey {
        override val kind: EntityKind get() = EntityKind.BLOB

        override val canonicalParts: List<String> get() = listOf(hash)

        companion object {
            operator fun invoke(hash: String): Key = Key(gitHash(hash))
        }
    }
}
