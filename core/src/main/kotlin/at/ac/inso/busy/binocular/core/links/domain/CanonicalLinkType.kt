package at.ac.inso.busy.binocular.core.links.domain

/** A Link type that the domain model names and `core` interprets, such as closes. */
enum class CanonicalLinkType(
    override val label: String,
) : LinkType {
    CLOSES("closes"),
    CONTAINS("contains"),
    RUNS_FOR("runs for"),
    MENTIONS("mentions"),
    BLOCKS("blocks"),
    DUPLICATES("duplicates"),
    RELATES_TO("relates to"),
    RENAMED_TO("renamed to"),
    AUTHORED_BY("authored by"),
    CHANGED_IN("changed in"),
    LABELLED("labelled"),
    ASSIGNED_TO("assigned to"),
    PART_OF("part of"),
    RESULT_OF("result of"),
    TARGETS("targets"),
    PLANNED_IN("planned in"),
    OF("of"),
    ON("on"),
    POINTS_AT("points at"),
    OLD_CONTENT("old content"),
    NEW_CONTENT("new content"),
}
