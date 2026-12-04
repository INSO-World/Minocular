package at.ac.inso.busy.binocular.core.project.domain

/** The key of a Source that the Operator gives the Source in the Project configuration, such as `backend-git`. */
data class SourceId(
    val value: String
) {
    init {
        require(value.isNotBlank()) { "SourceId must not be blank" }
    }
}
