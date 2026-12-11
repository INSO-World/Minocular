package at.ac.inso.busy.binocular.core.project.domain

/**
 * The unit of analysis: the Sources that the user declares as one body of software work. [sources] holds at least one Source and
 * each Source id once, in the order of the Project configuration (`project.md`, section "The order of the Sources"). The order is
 * the reason for a List instead of a Set; a Set would also keep two Sources with one Source id that differ in another field.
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
