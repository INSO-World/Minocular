package at.ac.inso.busy.binocular.core.recording.domain

/** The id of one Indexing Run: unique in the store across every Project, and never given again (`ports.md`, row `RunRegistry`). */
data class IndexingRunId(
    val value: String
) {
    init {
        require(value.isNotBlank()) { "IndexingRunId must not be blank" }
    }
}
