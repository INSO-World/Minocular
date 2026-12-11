package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.links.domain.ExternalReference
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * A tracked item of work or reported problem in an ITS Source (`CONTEXT.md`, Issue). The number is `Key.number`.
 * Null: no Fact states the value yet (ADR 0008).
 */
data class Issue(
    override val project: ProjectId,
    override val key: Key,
    val title: String?,
    val body: String?,
    /** The state as the Provider states the state, such as `open` or "In Progress". */
    val state: String?,
    /** The Status category that `core` derives from the state: `its.md`, section "Issue and Status category". */
    val statusCategory: StatusCategory?,
    val present: Boolean?,
    /** The Link "authored by". */
    val author: Account.Key?,
    /** The Links "assigned to". */
    val assignees: Set<Account.Key>,
    /** The Links "labelled". */
    val labels: Set<Label.Key>,
    /** The Links "targets". */
    val milestones: Set<Milestone.Key>,
    /** The Links "planned in". */
    val sprints: Set<Sprint.Key>,
    /** The Links "relates to" to the targets that no Source of the Project holds. */
    val externalReferences: Set<ExternalReference.Key>,
) : Entity<Issue.Key>() {
    /** The key of an Issue: the Source and the number as `domain-model.md` writes the number, such as `#12` or `SHOP-123`. */
    data class Key(
        val sourceId: SourceId,
        val number: String,
    ) : EntityKey {
        init {
            require(number.isNotBlank()) { "Issue.Key number must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.ISSUE

        override val canonicalParts: List<String> get() = listOf(sourceId.value, number)
    }

    companion object {
        val CREATED_TIME = CanonicalAttribute("created time")
        val CLOSED_TIME = CanonicalAttribute("closed time")
        val UPDATED_TIME = CanonicalAttribute("updated time")
        val WEB_URL = CanonicalAttribute("web URL")
    }
}
