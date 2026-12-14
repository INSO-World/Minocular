package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.vcs.domain.Commit

/**
 * A proposal to merge changes into a Ref, tracked in an ITS Source (`CONTEXT.md`, Change Request). The number is
 * `Key.number`. Null: no Fact states the value yet (ADR 0008).
 */
data class ChangeRequest(
    override val project: ProjectId,
    override val key: Key,
    val title: String?,
    val body: String?,
    /** The state as the Provider states the state, such as `opened` or `merged`. */
    val state: String?,
    val present: Boolean?,
    /** The attribute `has conflicts`: `its.md`, section "Merge conflict state of a Change Request". */
    val hasConflicts: Boolean?,
    /** The paths of the attributes `conflicting file[…]`. */
    val conflictingFiles: Set<String>,
    /** The Link "authored by". */
    val author: Account.Key?,
    /** The Links "assigned to". */
    val assignees: Set<Account.Key>,
    /** The Links "labelled". */
    val labels: Set<Label.Key>,
    /** The Links "contains". */
    val commits: Set<Commit.Key>,
    /** The Links "closes". */
    val closes: Set<Issue.Key>,
) : Entity<ChangeRequest.Key>() {
    /** The key of a Change Request: the Source and the Provider's number, such as `!214`. */
    data class Key(
        val sourceId: SourceId,
        val number: String,
    ) : EntityKey {
        init {
            require(number.isNotBlank()) { "ChangeRequest.Key number must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.CHANGE_REQUEST

        override val canonicalParts: List<String> get() = listOf(sourceId.value, number)
    }

    companion object {
        val CREATED_TIME = CanonicalAttribute("created time")
        val CLOSED_TIME = CanonicalAttribute("closed time")
        val UPDATED_TIME = CanonicalAttribute("updated time")
        val WEB_URL = CanonicalAttribute("web URL")
        val SOURCE_REF = CanonicalAttribute("source Ref")
        val TARGET_REF = CanonicalAttribute("target Ref")
    }
}
