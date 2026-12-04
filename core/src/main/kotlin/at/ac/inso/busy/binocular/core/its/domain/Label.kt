package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * A named tag of one ITS Source, such as the GitHub label "bug" (`CONTEXT.md`, Label). The name is `Key.name`.
 * Null: no Fact states the value yet (ADR 0008).
 */
data class Label(
    override val project: ProjectId,
    override val key: Key,
    val color: String?,
    val description: String?,
    val present: Boolean?,
) : Entity<Label.Key>() {
    /** The key of a Label: the Source and the name, because the Provider's `labeled` event names the label and not its id. */
    data class Key(
        val sourceId: SourceId,
        val name: String,
    ) : EntityKey {
        init {
            require(name.isNotBlank()) { "Label.Key name must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.LABEL

        override val canonicalParts: List<String> get() = listOf(sourceId.value, name)
    }
}
