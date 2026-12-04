package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.recording.domain.EntityKey

/**
 * A relation between two entities, possibly of different Source kinds, with its Link type, target and origin.
 * Only a Link of the Link type mentions has a keyword, the word in front of the Mention it comes from.
 */
data class Link(
    val from: EntityKey,
    val type: LinkType,
    val target: LinkTarget,
    val origin: LinkOrigin,
    val keyword: String? = null,
) {
    init {
        require(keyword == null || type == CanonicalLinkType.MENTIONS) { "only the Link type mentions has a keyword" }
        require(keyword == null || keyword.isNotBlank()) { "keyword must be null or not blank" }
    }
}
