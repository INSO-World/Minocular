package at.ac.inso.busy.binocular.core.project.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ProviderInstanceTest {
    @Test
    fun `git without a host equals the git constant`() {
        assertEquals(ProviderInstance.GIT, ProviderInstance(Provider.GIT, null))
    }

    @Test
    fun `git with a host is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProviderInstance(Provider.GIT, "github.com") }
    }

    @Test
    fun `a non-git provider without a host is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProviderInstance(Provider.GITLAB, null) }
    }

    @Test
    fun `a non-git provider with a blank host is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProviderInstance(Provider.GITLAB, " ") }
    }

    @Test
    fun `two hosts of one provider give two unequal provider instances`() {
        val gitlabCom = ProviderInstance(Provider.GITLAB, "gitlab.com")
        val gitlabExample = ProviderInstance(Provider.GITLAB, "gitlab.example.org")
        assertNotEquals(gitlabCom, gitlabExample)
        assertEquals(Provider.GITLAB, gitlabCom.provider)
        assertEquals("gitlab.com", gitlabCom.host)
        assertEquals("gitlab.example.org", gitlabExample.host)
    }
}
