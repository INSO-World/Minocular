package at.ac.inso.busy.binocular.core.links.domain

/** The Link type as one Provider names it, such as `jira:Blocks`; a mapping interprets it. */
data class ProviderLinkType(
    override val label: String,
) : LinkType {
    init {
        require(label.isNotBlank()) { "label must not be blank" }
    }
}
