// The Run summary that `core` records at the end of an Indexing Run. Ports that use the types of this file: `RunRegistry`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId

/** The per-Source account of what one Indexing Run examined and recorded, with its end and its Rebuild. */
data class RunSummary(
    val runId: IndexingRunId,
    val end: RunEnd,
    val sources: List<SourceSummary>,
    val kindsNotRead: Set<SourceKind>,
    /** Why the Indexing Run failed: ADR 0007, row 3; null for every other end. */
    val failureReason: String?,
) {
    /** Whether the projections include the Facts of the Indexing Run: `indexing.md`, section "Rebuild". */
    val rebuildCompleted: Boolean get() = end == RunEnd.COMPLETED

    init {
        require(end != RunEnd.INTERRUPTED) { "a Run summary ends as COMPLETED, CANCELLED or FAILED" }
        require((end == RunEnd.FAILED) == (failureReason != null)) { "a failed Indexing Run, and no other, has a failureReason" }
        require(failureReason == null || failureReason.isNotBlank()) { "failureReason must not be blank" }
        require(sources.map { it.sourceId }.distinct().size == sources.size) { "every Source appears once in a Run summary" }
    }
}

/** The account of one Source in the Run summary: what the run examined and recorded, and what it warns about. */
data class SourceSummary(
    val sourceId: SourceId,
    val rangeExamined: IndexWindow?,
    val itemsExamined: Long,
    val factsByKind: Map<EntityKind, Long>,
    val outcome: SourceOutcome,
    val warnings: List<String>,
) {
    init {
        require(itemsExamined >= 0) { "itemsExamined must not be negative: $itemsExamined" }
        require(factsByKind.values.all { it >= 0 }) { "factsByKind must not hold a negative number: $factsByKind" }
        val recordedFacts = factsByKind.values.any { it > 0 }
        require(outcome != SourceOutcome.CHANGES || recordedFacts) { "changes needs at least one Fact" }
        require(outcome != SourceOutcome.NO_CHANGES || !recordedFacts) { "no changes has no Fact" }
        require(itemsExamined > 0 || outcome == SourceOutcome.WINDOW_CLOSED || warnings.isNotEmpty()) {
            "no examined item needs a warning, unless the Index window is closed"
        }
        require(outcome != SourceOutcome.NO_CHANGES || itemsExamined > 0) { "no changes needs examined items" }
        require(outcome != SourceOutcome.NOTHING_EXAMINED || itemsExamined == 0L) { "nothing examined has no examined item" }
        // NOTHING_EXAMINED may have Facts: a full run that reads no item records "present, no" for each stored item
        // (`recording.md`, section "A cleared attribute and an item that the Source no longer holds", point 3).
        require(outcome != SourceOutcome.WINDOW_CLOSED || (itemsExamined == 0L && !recordedFacts)) {
            "a closed Index window has neither examined items nor Facts"
        }
    }
}

/** What one Source of the Run summary reports: changes, no changes, nothing examined, or a closed Index window. */
enum class SourceOutcome { CHANGES, NO_CHANGES, NOTHING_EXAMINED, WINDOW_CLOSED }
