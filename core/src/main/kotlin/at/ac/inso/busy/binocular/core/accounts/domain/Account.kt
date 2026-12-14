package at.ac.inso.busy.binocular.core.accounts.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * An identity of one Provider instance inside one Project (`CONTEXT.md`, Account). Only an Account holds the
 * Identifying attributes of a user: `accounts.md`, point 1. The Provider user id of a GitHub or GitLab Account is
 * `Key.providerKey`. Null: no Fact states the value yet (ADR 0008).
 */
data class Account(
    override val project: ProjectId,
    override val key: Key,
    val name: String?,
    val email: String?,
    val login: String?,
    /** The URL of the avatar image that the Provider gives. */
    val avatar: String?,
) : Entity<Account.Key>() {
    /** The key of an Account: the Provider instance and the Provider's own key of the identity; for git the key of `accounts.md`, point 3. */
    data class Key(
        val providerInstance: ProviderInstance,
        val providerKey: String,
    ) : EntityKey {
        init {
            require(providerKey.isNotBlank()) { "providerKey must not be blank" }
            require(providerKey == providerKey.trim()) { "providerKey must have no whitespace at its start or its end" }
            if (providerInstance == ProviderInstance.GIT) {
                require(providerKey == providerKey.lowercase()) { "a git Account key is lower-cased" }
            }
        }

        override val kind: EntityKind get() = EntityKind.ACCOUNT

        override val canonicalParts: List<String> get() =
            listOf(
                providerInstance.provider.name,
                providerInstance.host.orEmpty(),
                providerKey
            )

        companion object {
            /** The git Account of an identity that git states; a name and an email hold no `<` and no `>`, so no name collides with an email. */
            fun git(
                name: String,
                email: String,
            ) = Key(ProviderInstance.GIT, email.trim().ifEmpty { "${name.trim()} <>".trim() }.lowercase())
        }
    }

    companion object {
        val WEB_URL = CanonicalAttribute("web URL")
    }
}
