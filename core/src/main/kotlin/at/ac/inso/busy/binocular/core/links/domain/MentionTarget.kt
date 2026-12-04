package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey

/** What a Mention points at: a number in one Source, or the entity itself. */
sealed interface MentionTarget {
    /** A number of one Source, such as `#12`, which `core` resolves to the Issue or Change Request of that Source. */
    data class Number(
        val sourceId: SourceId,
        val number: String,
    ) : MentionTarget {
        init {
            require(number.isNotBlank()) { "number must not be blank" }
        }
    }

    /** The entity itself. */
    data class Entity(
        val key: EntityKey,
    ) : MentionTarget
}
