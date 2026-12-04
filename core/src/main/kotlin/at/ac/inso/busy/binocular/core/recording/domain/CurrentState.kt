package at.ac.inso.busy.binocular.core.recording.domain

/**
 * What an entity looks like now, derived from its Facts.
 * `hasTruncatedHistory` marks an entity with Truncated history.
 */
data class CurrentState(
    val entity: EntityKey,
    val values: List<CurrentValue>,
    val hasTruncatedHistory: Boolean,
)
