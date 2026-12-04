package at.ac.inso.busy.binocular.core.recording.domain

/** The Provider's own id of the statement that a Reported fact comes from. */
data class ProviderStatementId(
    val value: String
) {
    init {
        require(value.isNotBlank()) { "ProviderStatementId must not be blank" }
    }
}
