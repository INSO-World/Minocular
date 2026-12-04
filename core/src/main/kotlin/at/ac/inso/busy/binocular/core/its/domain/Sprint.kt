package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import java.time.Instant

/**
 * One fixed period of a cadence in which a team works on the Issues planned in the period, such as a Jira sprint
 * (`CONTEXT.md`, Sprint). Null: no Fact states the value yet (ADR 0008).
 */
data class Sprint(
    override val project: ProjectId,
    override val key: Key,
    val name: String?,
    val start: Instant?,
    val end: Instant?,
    /** The state as the Provider states the state, such as `active` or `closed`. */
    val state: String?,
    val present: Boolean?,
) : Entity<Sprint.Key>() {
    init {
        requireMillis(start, end)
    }

    /** The key of a Sprint: the Source and the Provider's id. */
    data class Key(
        val sourceId: SourceId,
        val providerId: String,
    ) : EntityKey {
        init {
            require(providerId.isNotBlank()) { "Sprint.Key providerId must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.SPRINT

        override val canonicalParts: List<String> get() = listOf(sourceId.value, providerId)
    }
}
