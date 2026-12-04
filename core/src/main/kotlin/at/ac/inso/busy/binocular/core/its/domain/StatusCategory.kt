package at.ac.inso.busy.binocular.core.its.domain

/**
 * Where the work of an Issue stands, as one value of a flat set per Project.
 * Not an enum: the set stays open to extension.
 */
data class StatusCategory(
    val name: String,
) {
    init {
        require(name.isNotBlank()) { "StatusCategory name must not be blank" }
    }

    companion object {
        val TO_DO = StatusCategory("to do")
        val IN_PROGRESS = StatusCategory("in progress")
        val DONE = StatusCategory("done")
    }
}
