package at.ac.inso.busy.binocular.core.project.application.port.outbound

import at.ac.inso.busy.binocular.core.project.domain.Project

/** A ProjectCatalog that holds the Projects of the configuration in memory. A test may replace them before a use case reads them. */
class FakeProjectCatalog(
    vararg projects: Project,
) : ProjectCatalog {
    @Volatile
    var configured: List<Project> = projects.toList()

    override fun projects(): List<Project> = configured
}
