package at.ac.inso.busy.binocular.core.recording.application.port.outbound

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.Fact

/** All Facts of each entity in ascending time order, batch by key: row "read ports" of `docs/architecture/ports.md`. */
interface EntityFactReader {
    fun facts(
        projectId: ProjectId,
        entities: Set<EntityKey>
    ): Map<EntityKey, List<Fact>>
}
