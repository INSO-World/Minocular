package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId

/**
 * One list: the keys of the entities of one kind of one Project with a Fact inside one time range.
 * `attribute` and `linkFilter` narrow the list; `cursor` names the page to read.
 */
data class ListQuery(
    val projectId: ProjectId,
    val entityKind: EntityKind,
    val timeRange: TimeRange,
    val pageSize: Int,
    val attribute: CanonicalAttribute? = null,
    val linkFilter: LinkFilter? = null,
    val cursor: ListCursor? = null,
) {
    init {
        require(pageSize >= 1) { "pageSize must be at least 1" }
    }
}
