// The Checkpoint of each Source kind. Ports that use the types of this file: `CiSource`, `FactLog`, `ItsSource`, `VcsSource`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.Ref
import java.time.Instant
import java.time.temporal.ChronoUnit

/** The recorded position up to which one Source has been read, and from which the next incremental run continues. */
sealed interface Checkpoint {
    val sourceId: SourceId
}

/** The Checkpoint of one Ref: the Commit that the Walk of the Ref has reached. */
data class VcsCheckpoint(
    val ref: Ref.Key,
    val reached: Commit.Key,
) : Checkpoint {
    override val sourceId: SourceId get() = ref.sourceId
}

/** The Checkpoint of an ITS Source: the point in time up to which the Source has been read. */
class ItsCheckpoint(
    override val sourceId: SourceId,
    upTo: Instant,
) : Checkpoint {
    val upTo: Instant = upTo.truncatedTo(ChronoUnit.MILLIS)

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is ItsCheckpoint && fields() == other.fields()
    }

    override fun hashCode(): Int = fields().hashCode()

    override fun toString(): String = "ItsCheckpoint(sourceId=$sourceId, upTo=$upTo)"

    private fun fields() = listOf(sourceId, upTo)
}

/** The Checkpoint of a CI Source: the point in time up to which the Source has been read. */
class CiCheckpoint(
    override val sourceId: SourceId,
    upTo: Instant,
) : Checkpoint {
    val upTo: Instant = upTo.truncatedTo(ChronoUnit.MILLIS)

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is CiCheckpoint && fields() == other.fields()
    }

    override fun hashCode(): Int = fields().hashCode()

    override fun toString(): String = "CiCheckpoint(sourceId=$sourceId, upTo=$upTo)"

    private fun fields() = listOf(sourceId, upTo)
}

/** A Ref and the Commit that the Ref points at. */
data class RefHead(
    val ref: Ref.Key,
    val head: Commit.Key,
)
