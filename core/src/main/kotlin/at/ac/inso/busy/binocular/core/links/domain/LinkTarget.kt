package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.recording.domain.EntityKey

/** What a Link points at: an entity, a target `core` resolves later, or an External reference. */
sealed interface LinkTarget {
    /** The entity that the store holds. */
    data class Resolved(
        val key: EntityKey,
    ) : LinkTarget

    /** A target no Source of the Project holds yet, such as (S, `#12`), which `core` resolves in a later Rebuild. */
    data class Unresolved(
        val target: MentionTarget,
    ) : LinkTarget

    /** The External reference outside the Project, identified by the URL that the Provider gives. */
    data class External(
        val reference: ExternalReference.Key,
    ) : LinkTarget
}
