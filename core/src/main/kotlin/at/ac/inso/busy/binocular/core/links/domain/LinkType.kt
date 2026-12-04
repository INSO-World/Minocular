package at.ac.inso.busy.binocular.core.links.domain

/** The kind of a Link, such as closes, contains or blocks; the name of the Provider or a canonical name. */
sealed interface LinkType {
    val label: String
}
