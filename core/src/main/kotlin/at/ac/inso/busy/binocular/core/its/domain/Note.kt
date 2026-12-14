package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * A piece of discussion text attached to an Issue or a Change Request (`CONTEXT.md`, Note). A System Note is a Note
 * with `system` true and has no class of its own: ADR 0008, decision 1. Null: no Fact states the value yet.
 */
data class Note(
    override val project: ProjectId,
    override val key: Key,
    val body: String?,
    /** True for a System Note, which the Provider writes instead of a person: `its.md`, section "Note and System Note". */
    val system: Boolean?,
    val present: Boolean?,
    /** The Link "authored by". */
    val author: Account.Key?,
    /** The Link "on" to the Issue of the Note; null for a Note on a Change Request. */
    val onIssue: Issue.Key?,
    /** The Link "on" to the Change Request of the Note; null for a Note on an Issue. */
    val onChangeRequest: ChangeRequest.Key?,
) : Entity<Note.Key>() {
    init {
        require(onIssue == null || onChangeRequest == null) { "a Note is on one Issue or on one Change Request, not on both" }
    }

    /** The key of a Note: the Source and the Provider's id. */
    data class Key(
        val sourceId: SourceId,
        val providerId: String,
    ) : EntityKey {
        init {
            require(providerId.isNotBlank()) { "Note.Key providerId must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.NOTE

        override val canonicalParts: List<String> get() = listOf(sourceId.value, providerId)
    }

    companion object {
        val CREATED_TIME = CanonicalAttribute("created time")
        val UPDATED_TIME = CanonicalAttribute("updated time")
    }
}
