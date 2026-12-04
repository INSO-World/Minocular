package at.ac.inso.busy.binocular.core.recording.domain

/** One page of keys, and the cursor of the next page or null when the list ends. */
data class KeyPage(
    val keys: List<EntityKey>,
    val next: ListCursor?,
)
