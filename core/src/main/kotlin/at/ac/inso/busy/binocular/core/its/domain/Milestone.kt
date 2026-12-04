package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import java.time.Instant

/**
 * A named target of an ITS Source with a due date, that Issues target (`CONTEXT.md`, Milestone).
 * Null: no Fact states the value yet (ADR 0008).
 */
data class Milestone(
    override val project: ProjectId,
    override val key: Key,
    val title: String?,
    val dueDate: Instant?,
    /** The state as the Provider states the state, such as `active` or `closed`. */
    val state: String?,
    val present: Boolean?,
) : Entity<Milestone.Key>() {
    init {
        requireMillis(dueDate)
    }

    /** The key of a Milestone: the Source and the Provider's id. */
    data class Key(
        val sourceId: SourceId,
        val providerId: String,
    ) : EntityKey {
        init {
            require(providerId.isNotBlank()) { "Milestone.Key providerId must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.MILESTONE

        override val canonicalParts: List<String> get() = listOf(sourceId.value, providerId)
    }
}
