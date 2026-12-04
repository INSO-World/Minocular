package at.ac.inso.busy.binocular.core.recording.domain

/** One Link type, as the Canonical attribute that names it, and one target key, as a filter of a list. */
data class LinkFilter(
    val linkType: CanonicalAttribute,
    val target: EntityKey,
) {
    init {
        require(linkType.member == null) { "linkType must have no member" }
    }
}
