// The run snapshot that a consumer polls while an Indexing Run is active. Ports that use the types of this file: `RunRegistry`, `RunStatusReader`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import java.time.Instant
import java.time.temporal.ChronoUnit

/** The persisted state a consumer polls: the active work of one Project, per Source kind and for the Rebuild. */
data class RunSnapshot(
    val work: ActiveWork,
    val projectId: ProjectId,
    val kinds: List<SourceKindProgress>,
    val rebuild: RebuildProgress,
    val warnings: List<String>,
) {
    init {
        require(kinds.map { it.kind }.distinct().size == kinds.size) { "every Source kind appears once in a run snapshot" }
        require((work is ActiveWork.Run) == kinds.isNotEmpty()) {
            "an Indexing Run reads at least one Source kind, and a Rebuild on its own reads none"
        }
    }
}

/** The progress of one Source kind in the run snapshot, with the As-of time once the kind is done. */
class SourceKindProgress(
    val kind: SourceKind,
    val state: KindState,
    val itemsRead: Long,
    val providerTotal: Long?,
    asOf: Instant?,
) {
    val asOf: Instant? = asOf?.truncatedTo(ChronoUnit.MILLIS)

    init {
        require(itemsRead >= 0) { "itemsRead must not be negative: $itemsRead" }
        require(providerTotal == null || providerTotal >= 0) { "providerTotal must not be negative: $providerTotal" }
        require((state == KindState.DONE) == (this.asOf != null)) { "only a done Source kind has an As-of time" }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is SourceKindProgress && fields() == other.fields()
    }

    override fun hashCode(): Int = fields().hashCode()

    override fun toString(): String =
        "SourceKindProgress(kind=$kind, state=$state, itemsRead=$itemsRead, providerTotal=$providerTotal, asOf=$asOf)"

    private fun fields() = listOf(kind, state, itemsRead, providerTotal, asOf)
}

/** The state of one Source kind inside the run snapshot. */
enum class KindState { WAITING, READING, DONE, CANCELLED, FAILED, INTERRUPTED }
