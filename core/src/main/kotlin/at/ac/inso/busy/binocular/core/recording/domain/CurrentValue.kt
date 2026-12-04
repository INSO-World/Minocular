package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId

/** The value of one Canonical attribute of one entity from one Source in the Current state. */
data class CurrentValue(
    val sourceId: SourceId,
    val attribute: CanonicalAttribute,
    val value: Value,
)
