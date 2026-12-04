package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Provider
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ProviderEventTest {
    @Test
    fun `a provider event key holds its source and provider id and has the kind provider event`() {
        val sourceId = SourceId("jira-its")
        val key = ProviderEvent.Key(sourceId, "10023")
        assertEquals(sourceId, key.sourceId)
        assertEquals("10023", key.providerId)
        assertEquals(EntityKind.PROVIDER_EVENT, key.kind)
    }

    @Test
    fun `a blank provider id is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProviderEvent.Key(SourceId("jira-its"), " ") }
        assertFailsWith<IllegalArgumentException> { ProviderEvent.Key(SourceId("jira-its"), "") }
    }

    @Test
    fun `two provider event keys of different provider ids are unequal`() {
        assertNotEquals(ProviderEvent.Key(SourceId("jira-its"), "10023"), ProviderEvent.Key(SourceId("jira-its"), "10024"))
    }

    @Test
    fun `a provider event holds its iid, its key and its author`() {
        val project = ProjectId("P")
        val bob = Account.Key(ProviderInstance(Provider.GITHUB, "github.com"), "583232")
        val event = ProviderEvent(project, ProviderEvent.Key(SourceId("github-its"), "501"), bob)
        assertEquals(Iid.of(project), event.iid.project)
        assertEquals("501", event.key.providerId)
        assertEquals(bob, event.author)
    }
}
