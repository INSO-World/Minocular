package at.ac.inso.busy.binocular.core.links.application.port.outbound

import at.ac.inso.busy.binocular.core.links.domain.Link
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey

/** Links from or to each entity, batch by key: row "read ports" of `docs/architecture/ports.md`. */
interface LinkReader {
    fun links(
        projectId: ProjectId,
        entities: Set<EntityKey>,
    ): Map<EntityKey, List<Link>>
}
