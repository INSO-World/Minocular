package at.ac.inso.busy.binocular.core.project.domain

/**
 * The unit of analysis: a non-empty set of Sources that the user declares as one body of software work. [sources] keeps the order
 * of the Project configuration (`project.md`, section "The order of the Sources").
 */
data class Project(
    val id: ProjectId,
    val sources: List<Source>
) {
    /** The iid of the Project, whose first 48 bits are the Project prefix of every entity of the Project: ADR 0008. */
    val iid: Iid = Iid.of(id)

    init {
        require(sources.isNotEmpty()) { "Project ${id.value} must have at least one Source" }
        require(sources.all { it.projectId == id }) { "Project ${id.value} has a Source of another Project" }
        require(sources.map { it.id }.distinct().size == sources.size) {
            "Project ${id.value} has two Sources with the same Source id"
        }
    }
}
