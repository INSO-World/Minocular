package at.ac.inso.busy.binocular.core.project.domain

/** The id of a Project. */
data class ProjectId(
    val value: String
) {
    init {
        require(value.isNotBlank()) { "ProjectId must not be blank" }
    }
}
