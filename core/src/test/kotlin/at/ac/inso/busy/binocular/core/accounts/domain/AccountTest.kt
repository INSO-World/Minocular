package at.ac.inso.busy.binocular.core.accounts.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Provider
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class AccountTest {
    private val github = ProviderInstance(Provider.GITHUB, "github.com")

    @Test
    fun `an account key holds its provider instance and provider key and has the kind account`() {
        val key = Account.Key(github, "583231")
        assertEquals(github, key.providerInstance)
        assertEquals("583231", key.providerKey)
        assertEquals(EntityKind.ACCOUNT, key.kind)
    }

    @Test
    fun `the git factory holds the git provider instance and the email`() {
        val key = Account.Key.git("Alice", "alice@example.org")
        assertEquals(ProviderInstance.GIT, key.providerInstance)
        assertEquals("alice@example.org", key.providerKey)
    }

    @Test
    fun `the git factory lower-cases the email`() {
        assertEquals(Account.Key.git("Alice", "alice@example.org"), Account.Key.git("Alice", "Alice@Example.org"))
    }

    @Test
    fun `the git factory removes the whitespace around the email`() {
        assertEquals(Account.Key.git("Alice", "alice@example.org"), Account.Key.git("Alice", "  Alice@Example.org  "))
    }

    @Test
    fun `a git identity without an email is keyed by its name`() {
        assertEquals("alice <>", Account.Key.git(" Alice ", " ").providerKey)
        assertEquals(Account.Key.git("alice", ""), Account.Key.git("Alice", ""))
    }

    @Test
    fun `a git identity without a name and an email is the account of no stated author`() {
        assertEquals("<>", Account.Key.git("", "").providerKey)
        assertEquals("<>", Account.Key.git(" ", " ").providerKey)
    }

    @Test
    fun `the name is no part of the key when the identity has an email`() {
        assertEquals(Account.Key.git("Alice", "alice@example.org"), Account.Key.git("A. Example", "alice@example.org"))
        assertEquals("alice@example.org", Account.Key.git("", "alice@example.org").providerKey)
    }

    @Test
    fun `an identity without an email never collides with an email`() {
        assertNotEquals(Account.Key.git("alice", ""), Account.Key.git("", "alice"))
    }

    @Test
    fun `a blank provider key is rejected`() {
        assertFailsWith<IllegalArgumentException> { Account.Key(github, "") }
        assertFailsWith<IllegalArgumentException> { Account.Key(ProviderInstance.GIT, " ") }
    }

    @Test
    fun `whitespace around a provider key is rejected for every provider instance`() {
        assertFailsWith<IllegalArgumentException> { Account.Key(ProviderInstance.GIT, " alice@example.org") }
        assertFailsWith<IllegalArgumentException> { Account.Key(github, "583231 ") }
    }

    @Test
    fun `the parts of an account key hold the provider, the host and the provider key`() {
        assertEquals(listOf("GITHUB", "github.com", "583231"), Account.Key(github, "583231").canonicalParts)
    }

    @Test
    fun `an upper-case provider key for git is rejected`() {
        assertFailsWith<IllegalArgumentException> { Account.Key(ProviderInstance.GIT, "Alice@Example.org") }
    }

    @Test
    fun `a lower-case provider key for git is accepted`() {
        assertEquals("alice@example.org", Account.Key(ProviderInstance.GIT, "alice@example.org").providerKey)
    }

    @Test
    fun `an upper-case provider key for a github provider instance at github com is accepted and kept`() {
        val key = Account.Key(github, "Alice@Example.org")
        assertEquals(github, key.providerInstance)
        assertEquals("Alice@Example.org", key.providerKey)
    }

    @Test
    fun `two account keys of different provider instances are unequal`() {
        assertNotEquals(Account.Key(ProviderInstance.GIT, "alice@example.org"), Account.Key(github, "alice@example.org"))
    }

    @Test
    fun `two account keys of one provider instance with different provider keys are unequal`() {
        assertNotEquals(Account.Key(github, "583231"), Account.Key(github, "583232"))
    }

    @Test
    fun `an account holds its iid, its key and its identifying attributes`() {
        val project = ProjectId("P")
        val account = Account(project, Account.Key(github, "583231"), "Alice", null, "alice", "https://avatars.example.org/u/583231")
        assertEquals(Iid.of(project), account.iid.project)
        assertEquals(Account.Key(github, "583231"), account.key)
        assertEquals("Alice", account.name)
        assertEquals(null, account.email)
        assertEquals("alice", account.login)
        assertEquals("https://avatars.example.org/u/583231", account.avatar)
    }

    @Test
    fun `the constant of LEG-2 names the exact spelling of the missing attribute`() {
        assertEquals(CanonicalAttribute("web URL"), Account.WEB_URL)
    }
}
