// The Rebuild of the projections. Ports that use the types of this file: `FactLog`, `RebuildProjections`, `RunRegistry`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.links.domain.Link
import at.ac.inso.busy.binocular.core.links.domain.Mention
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.CurrentState
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId

/** The id of a Rebuild on its own: unique in the store across every Project, and never given again (`ports.md`, row `RunRegistry`). */
data class RebuildId(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "RebuildId must not be blank" }
    }
}

/** The result of a begin of a Rebuild on its own. */
sealed interface RebuildStart {
    /** The Rebuild on its own began. */
    data class Started(
        val rebuildId: RebuildId,
    ) : RebuildStart

    /** Another Indexing Run or Rebuild on its own holds the Project. */
    data class AlreadyActive(
        val active: ActiveWork,
    ) : RebuildStart
}

/** The ends that `core` records for a Rebuild on its own. */
sealed interface RebuildEnd {
    /** The Rebuild recomputed every entity of its scope. */
    data object Completed : RebuildEnd

    /** The Rebuild failed for the reason: ADR 0007, row 3. */
    data class Failed(
        val reason: String,
    ) : RebuildEnd {
        init {
            require(reason.isNotBlank()) { "reason must not be blank" }
        }
    }
}

/** What a Rebuild on its own recomputes: every entity of the Project, or the entities after the Rebuild marker. */
enum class RebuildScope { EVERY_ENTITY, AFTER_REBUILD_MARKER }

/** The progress of the Rebuild in the run snapshot; no `total` while `core` has not counted the entities. */
data class RebuildProgress(
    val state: RebuildState,
    val recomputed: Long,
    val total: Long?,
) {
    init {
        require(recomputed >= 0) { "recomputed must not be negative: $recomputed" }
        require(recomputed <= (total ?: 0)) { "a Rebuild recomputes only entities that it has counted: $recomputed of $total" }
        require(state != RebuildState.DONE || recomputed == total) { "a Rebuild that is done has recomputed every entity it counted" }
        require(state != RebuildState.WAITING || recomputed == 0L) { "a Rebuild that waits has recomputed no entity: $recomputed" }
    }
}

/** The state of the Rebuild inside the run snapshot. */
enum class RebuildState { WAITING, REBUILDING, DONE, CANCELLED, FAILED, INTERRUPTED }

/**
 * One chunk of a Rebuild: the projections that replace the stored projections of its entities
 * (`indexing.md`, section "Rebuild", rule 4). An entity without a Current state, such as a Blob, has no element in `states`.
 */
data class ProjectionChunk(
    val projectId: ProjectId,
    val entities: Set<EntityKey>,
    val states: List<CurrentState>,
    val links: List<Link>,
    val mentions: Map<EntityKey, List<Mention>>,
    /** The Rebuild marker that the last chunk of a Rebuild sets; null for every other chunk. */
    val rebuildMarker: IndexingRunId?,
) {
    init {
        val owners = states.map { it.entity } + links.map { it.from } + mentions.keys
        require(entities.containsAll(owners)) { "a chunk holds only projections of its entities" }
        require(states.map { it.entity }.distinct().size == states.size) { "every entity has one Current state in a chunk" }
        require(links.distinct().size == links.size) { "every Link appears once in a chunk" }
    }
}
