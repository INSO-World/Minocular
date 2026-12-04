package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * The target of a Link that no Source of the Project holds (`CONTEXT.md`, External reference). The URL is `Key.url`.
 * `core` resolves the External reference to an entity once a Source of the Project holds the target.
 */
data class ExternalReference(
    override val project: ProjectId,
    override val key: Key,
) : Entity<ExternalReference.Key>() {
    /** The key of an External reference: the URL that the Provider gives. */
    @JvmInline
    value class Key(
        val url: String,
    ) : EntityKey {
        init {
            require(url.isNotBlank()) { "url must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.EXTERNAL_REFERENCE

        override val canonicalParts: List<String> get() = listOf(url)
    }
}
