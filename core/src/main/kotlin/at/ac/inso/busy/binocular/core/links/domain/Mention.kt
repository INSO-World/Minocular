package at.ac.inso.busy.binocular.core.links.domain

/**
 * Text inside a commit message, Issue or Note that points at another entity, such as "#12"; never a Fact.
 * The keyword is the word in front of the Mention, such as `fixes`, and null when the text holds none.
 */
data class Mention(
    val keyword: String?,
    val target: MentionTarget,
) {
    init {
        require(keyword == null || keyword.isNotBlank()) { "keyword must be null or not blank" }
    }
}
