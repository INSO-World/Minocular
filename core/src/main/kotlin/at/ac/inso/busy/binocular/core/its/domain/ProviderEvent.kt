package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * One change that an ITS Source or a CI Source records with its own id, its own time and its author, such as a Jira
 * changelog entry (`CONTEXT.md`, Provider event). Every other attribute of a Provider event is a Provider attribute.
 */
data class ProviderEvent(
    override val project: ProjectId,
    override val key: Key,
    /** The Link "authored by"; null while no Fact states the author, or when the Provider records no author. */
    val author: Account.Key?,
) : Entity<ProviderEvent.Key>() {
    /** The key of a Provider event: the Source and the Provider's own id of the change. */
    data class Key(
        val sourceId: SourceId,
        val providerId: String,
    ) : EntityKey {
        init {
            require(providerId.isNotBlank()) { "providerId must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.PROVIDER_EVENT

        override val canonicalParts: List<String> get() = listOf(sourceId.value, providerId)
    }
}
