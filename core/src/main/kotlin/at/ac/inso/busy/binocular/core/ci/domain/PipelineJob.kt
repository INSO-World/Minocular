package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * One unit of work of a Pipeline Run, such as a GitLab job or a GitHub workflow job (`CONTEXT.md`, Pipeline Job).
 * A retry of a Pipeline Job is a new Pipeline Job. Null: no Fact states the value yet (ADR 0008).
 */
data class PipelineJob(
    override val project: ProjectId,
    override val key: Key,
    val name: String?,
    /** The status as the Provider states the status, such as "failed" or "success". */
    val status: String?,
    /** The Link "part of". */
    val partOf: PipelineRun.Key?,
) : Entity<PipelineJob.Key>() {
    /** The key of a Pipeline Job: the Source and the Provider's id of the job. */
    data class Key(
        val sourceId: SourceId,
        val providerId: String,
    ) : EntityKey {
        init {
            require(providerId.isNotBlank()) { "providerId must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.PIPELINE_JOB

        override val canonicalParts: List<String> get() = listOf(sourceId.value, providerId)
    }

    companion object {
        val STAGE = CanonicalAttribute("stage")
        val CREATED_TIME = CanonicalAttribute("created time")
        val FINISHED_TIME = CanonicalAttribute("finished time")
    }
}
