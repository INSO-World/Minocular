package at.ac.inso.busy.binocular.core.project.domain

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProjectTest {
    private val p = ProjectId("P")

    private fun source(
        id: String,
        project: ProjectId = p,
        kind: SourceKind = SourceKind.VCS,
        instance: ProviderInstance = ProviderInstance.GIT,
    ) = Source(SourceId(id), project, kind, instance, "https://github.com/INSO-World/Binocular.git")

    @Test
    fun `a valid project holds its id and its two sources`() {
        val backend = source("backend-git")
        val frontend = source("frontend-git")
        val project = Project(p, listOf(backend, frontend))
        assertEquals(p, project.id)
        assertEquals(listOf(backend, frontend), project.sources)
        assertEquals(Iid.of(p), project.iid)
    }

    @Test
    fun `a project without a source is rejected`() {
        val e = assertFailsWith<IllegalArgumentException> { Project(p, emptyList()) }
        assertContains(e.message.orEmpty(), "Project P")
    }

    @Test
    fun `a project with a source of another project is rejected`() {
        val e =
            assertFailsWith<IllegalArgumentException> {
                Project(p, listOf(source("backend-git", project = ProjectId("Q"))))
            }
        assertContains(e.message.orEmpty(), "Project P")
    }

    @Test
    fun `two sources with one source id are rejected`() {
        val e =
            assertFailsWith<IllegalArgumentException> {
                Project(
                    p,
                    listOf(
                        source("backend-git", kind = SourceKind.VCS),
                        source("backend-git", kind = SourceKind.ITS),
                    ),
                )
            }
        assertContains(e.message.orEmpty(), "Project P")
        assertFailsWith<IllegalArgumentException> { Project(p, listOf(source("backend-git"), source("backend-git"))) }
    }

    @Test
    fun `a project keeps its sources in the order of the project configuration`() {
        // `project.md`, section "The order of the Sources". The order is not the alphabetical order of the Source ids.
        val order = listOf(source("frontend-git"), source("backend-git"), source("docs-git"))
        assertEquals(order, Project(p, order).sources)
    }

    @Test
    fun `two git sources of one project share the git provider instance`() {
        val backend = source("backend-git", instance = ProviderInstance(Provider.GIT, null))
        val frontend = source("frontend-git", instance = ProviderInstance(Provider.GIT, null))
        val project = Project(p, listOf(backend, frontend))
        assertEquals(setOf(ProviderInstance.GIT), project.sources.map { it.providerInstance }.toSet())
    }
}
