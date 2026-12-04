package at.ac.inso.busy.binocular.core.project.domain

/** One external system of one Source kind that exactly one Project reads from. */
data class Source(
    val id: SourceId,
    val projectId: ProjectId,
    val kind: SourceKind,
    val providerInstance: ProviderInstance,
    /** Where the Source is read, as plain text, because git accepts addresses such as `git@github.com:org/repo.git`. */
    val url: String,
) {
    init {
        require(url.isNotBlank()) { "Source ${id.value}: url must not be blank" }
        require(!CREDENTIALS.containsMatchIn(url)) { "Source ${id.value}: url must not hold credentials" }
    }

    private companion object {
        // A password in any scheme, and any user name in http and https, where the user name is often a token.
        val CREDENTIALS = Regex("""(https?://[^/?#]*|://[^/?#@]*:[^/?#]*)@""", RegexOption.IGNORE_CASE)
    }
}
