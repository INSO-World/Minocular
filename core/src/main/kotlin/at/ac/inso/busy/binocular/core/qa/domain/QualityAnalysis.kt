package at.ac.inso.busy.binocular.core.qa.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.Value
import at.ac.inso.busy.binocular.core.vcs.domain.Commit

/**
 * One run of a code-quality tool of a QA Source on one Commit, such as one Sonar analysis (`CONTEXT.md`, Quality
 * analysis). Proposal: goal G16 of `vision.md`. The branch and the Change Request of the analysis are Provider
 * attributes, so the class has no property for them: ADR 0008, decision 2. Null: no Fact states the value yet.
 */
data class QualityAnalysis(
    override val project: ProjectId,
    override val key: Key,
    /** The quality gate status as the Provider states the status, such as `OK` or `ERROR`. */
    val qualityGateStatus: String?,
    /** The attributes `measure[…]` by the name of the measure, such as `coverage` to 81.2. */
    val measures: Map<String, Value.Numeric>,
    /** The Link "runs for". */
    val runsFor: Commit.Key?,
) : Entity<QualityAnalysis.Key>() {
    /** The key of a Quality analysis: the QA Source and the Provider's key of the analysis, such as `AX-1`. */
    data class Key(
        val sourceId: SourceId,
        val providerKey: String,
    ) : EntityKey {
        init {
            require(providerKey.isNotBlank()) { "providerKey must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.QUALITY_ANALYSIS

        override val canonicalParts: List<String> get() = listOf(sourceId.value, providerKey)
    }
}
