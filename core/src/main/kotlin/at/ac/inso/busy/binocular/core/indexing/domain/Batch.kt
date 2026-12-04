// The batches that a Source port reads and that `FactLog` appends. Ports that use the types of this file: `CiSource`, `FactLog`, `ItsSource`, `VcsSource`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Attribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import java.time.Instant
import java.time.temporal.ChronoUnit

/** The Facts, the Commit stubs, the Blobs and the Checkpoint of one batch, all of one Project: invariant 7. */
data class FactBatch(
    val projectId: ProjectId,
    val facts: List<Fact>,
    val commitStubs: List<CommitStub> = emptyList(),
    val blobs: List<Blob> = emptyList(),
    val checkpoint: Checkpoint? = null,
) {
    init {
        require(facts.all { it.source.projectId == projectId }) { "every Fact of a batch belongs to the Project of the batch" }
        require(blobs.all { it.project == projectId }) { "every Blob of a batch belongs to the Project of the batch" }
        require(blobs.distinctBy { it.key }.size == blobs.size) { "a batch holds each Blob once" }
    }
}

/**
 * One batch of a Walk: the Facts of the Commits inside the Index window, the Commit stubs of the other Commits,
 * and the Blobs that the File changes name.
 */
data class VcsBatch(
    val facts: List<Fact>,
    val commitStubs: List<CommitStub>,
    val blobs: List<Blob>,
) {
    init {
        require(blobs.distinctBy { it.key }.size == blobs.size) { "a batch holds each Blob once" }
    }
}

/** The batches of one read. `core` closes the sequence, also when `core` stops early, so the adapter can free its connection. */
interface BatchSequence<out T> :
    Sequence<CallResult<T>>,
    AutoCloseable

/** One batch of an ITS or CI Source, up to the point in time it has reached, with the Provider's total when it has one. */
class ItemBatch(
    val facts: List<Fact>,
    reachedUpTo: Instant,
    val providerTotal: Long?,
) {
    val reachedUpTo: Instant = reachedUpTo.truncatedTo(ChronoUnit.MILLIS)

    init {
        require(this.providerTotal == null || this.providerTotal >= 0) { "providerTotal must not be negative: $providerTotal" }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is ItemBatch && fields() == other.fields()
    }

    override fun hashCode(): Int = fields().hashCode()

    override fun toString(): String = "ItemBatch(facts=$facts, reachedUpTo=$reachedUpTo, providerTotal=$providerTotal)"

    private fun fields() = listOf(facts, reachedUpTo, providerTotal)
}

/** The key of the latest Fact of one attribute of one entity of one Source. */
data class LatestFactKey(
    val sourceId: SourceId,
    val entity: EntityKey,
    val attribute: Attribute,
)
