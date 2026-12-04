package at.ac.inso.busy.binocular.core.project.application.port.outbound

import at.ac.inso.busy.binocular.core.project.domain.Project

/** Projects and their Sources, from configuration: row `ProjectCatalog` of `docs/architecture/ports.md`. */
interface ProjectCatalog {
    fun projects(): List<Project>
}
