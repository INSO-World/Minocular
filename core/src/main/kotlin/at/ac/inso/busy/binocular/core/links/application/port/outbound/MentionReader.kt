package at.ac.inso.busy.binocular.core.links.application.port.outbound

import at.ac.inso.busy.binocular.core.links.domain.Mention
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey

/** Mentions in the stored text of each entity, batch by key: row "read ports" of `docs/architecture/ports.md`. */
interface MentionReader {
    fun mentions(
        projectId: ProjectId,
        entities: Set<EntityKey>,
    ): Map<EntityKey, List<Mention>>
}
