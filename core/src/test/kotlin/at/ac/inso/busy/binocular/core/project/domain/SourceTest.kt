package at.ac.inso.busy.binocular.core.project.domain

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class SourceTest {
    private val project = ProjectId("P")

    private val accepted =
        listOf(
            "https://github.com/INSO-World/Binocular.git",
            "https://gitlab.example.org:8443/team/app",
            "https://example.org/org/repo@v1",
            "ssh://git@example.org:22/org/repo.git",
            "git@github.com:org/repo.git",
            "file:///srv/git/repo",
            "/srv/git/repo",
        )

    private val withCredentials =
        listOf(
            "https://alice:s3cret@github.com/org/repo.git",
            "https://s3cret@github.com/org/repo.git",
            "HTTP://s3cret@example.org/repo",
            "ssh://git:s3cret@example.org/repo",
        )

    private fun source(url: String) =
        Source(
            id = SourceId("backend-git"),
            projectId = project,
            kind = SourceKind.VCS,
            providerInstance = ProviderInstance.GIT,
            url = url,
        )

    @Test
    fun `a source reads the project it belongs to`() {
        val source = source("https://github.com/INSO-World/Binocular.git")
        assertEquals(project, source.projectId)
        assertEquals("https://github.com/INSO-World/Binocular.git", source.url)
    }

    @Test
    fun `a blank url is rejected`() {
        val e = assertFailsWith<IllegalArgumentException> { source(" ") }
        assertContains(e.message.orEmpty(), "Source backend-git: url must not be blank")
    }

    @Test
    fun `a url with credentials is rejected and the message does not hold the url`() {
        for (url in withCredentials) {
            val e = assertFailsWith<IllegalArgumentException> { source(url) }
            val message = e.message.orEmpty()
            assertContains(message, "Source backend-git: url must not hold credentials")
            assertFalse(message.contains("s3cret"))
        }
    }

    @Test
    fun `a url without credentials is accepted`() {
        for (url in accepted) {
            assertEquals(url, source(url).url)
        }
    }
}
