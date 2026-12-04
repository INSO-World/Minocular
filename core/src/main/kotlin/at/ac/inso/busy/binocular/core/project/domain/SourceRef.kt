package at.ac.inso.busy.binocular.core.project.domain

/** One Source of one Project, named by the Project id and the Source id. */
data class SourceRef(
    val projectId: ProjectId,
    val sourceId: SourceId,
)
