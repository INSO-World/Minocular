package at.ac.inso.busy.binocular.core.recording.domain

/** The name of the start of the next page of a list. */
data class ListCursor(
    val value: String
) {
    init {
        require(value.isNotBlank()) { "ListCursor must not be blank" }
    }
}
