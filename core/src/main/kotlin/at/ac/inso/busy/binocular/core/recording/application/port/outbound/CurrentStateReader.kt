package at.ac.inso.busy.binocular.core.recording.application.port.outbound

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.CurrentState
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey

/** Current state with Truncated history, batch by key: row "read ports" of `docs/architecture/ports.md`. */
interface CurrentStateReader {
    fun currentStates(
        projectId: ProjectId,
        entities: Set<EntityKey>
    ): Map<EntityKey, CurrentState>
}
