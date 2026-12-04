package at.ac.inso.busy.binocular.core.indexing.application.port.inbound

import at.ac.inso.busy.binocular.core.indexing.domain.RebuildScope
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildStart
import at.ac.inso.busy.binocular.core.project.domain.ProjectId

/** Inbound port `RebuildProjections`: `docs/architecture/use-cases.md`, section "Inbound use cases". */
interface RebuildProjections {
    fun rebuild(
        projectId: ProjectId,
        scope: RebuildScope,
    ): RebuildStart
}
