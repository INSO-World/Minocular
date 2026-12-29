package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.vcs.domain.Commit

/**
 * One execution of a CI Source's automation for a Commit (`CONTEXT.md`, Pipeline Run). A retry stays the same Pipeline
 * Run; the retried work is new Pipeline Jobs: `ci.md`. Null: no Fact states the value yet (ADR 0008).
 */
data class PipelineRun(
    override val project: ProjectId,
    override val key: Key,
    /** The status as the Provider states the status, such as "failed" or "success". */
    val status: String?,
    val present: Boolean?,
    /** The Link "runs for". */
    val runsFor: Commit.Key?,
) : Entity<PipelineRun.Key>() {
    /** The key of a Pipeline Run: the Source and the Provider's id of the pipeline or workflow run. */
    data class Key(
        val sourceId: SourceId,
        val providerId: String,
    ) : EntityKey {
        init {
            require(providerId.isNotBlank()) { "providerId must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.PIPELINE_RUN

        override val canonicalParts: List<String> get() = listOf(sourceId.value, providerId)
    }

    companion object {
        val CREATED_TIME = CanonicalAttribute("created time")
        val UPDATED_TIME = CanonicalAttribute("updated time")
        val STARTED_TIME = CanonicalAttribute("started time")
        val FINISHED_TIME = CanonicalAttribute("finished time")
        val COMMITTED_TIME = CanonicalAttribute("committed time")
        val DURATION = CanonicalAttribute("duration")
    }
}
