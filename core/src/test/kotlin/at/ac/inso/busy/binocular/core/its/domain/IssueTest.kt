package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.links.domain.ExternalReference
import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Provider
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class IssueTest {
    @Test
    fun `an issue key holds its source and number and has the kind issue`() {
        val sourceId = SourceId("jira-its")
        val key = Issue.Key(sourceId, "SHOP-123")
        assertEquals(sourceId, key.sourceId)
        assertEquals("SHOP-123", key.number)
        assertEquals(EntityKind.ISSUE, key.kind)
    }

    @Test
    fun `a blank number is rejected`() {
        assertFailsWith<IllegalArgumentException> { Issue.Key(SourceId("jira-its"), " ") }
        assertFailsWith<IllegalArgumentException> { Issue.Key(SourceId("jira-its"), "") }
    }

    @Test
    fun `a number that is not blank is accepted`() {
        assertEquals("#12", Issue.Key(SourceId("gitlab-its"), "#12").number)
    }

    @Test
    fun `two issue keys of the same number from two sources are unequal`() {
        assertNotEquals(Issue.Key(SourceId("jira-its"), "SHOP-123"), Issue.Key(SourceId("gitlab-its"), "SHOP-123"))
    }

    @Test
    fun `two issue keys of one source and number are equal`() {
        assertEquals(Issue.Key(SourceId("jira-its"), "SHOP-123"), Issue.Key(SourceId("jira-its"), "SHOP-123"))
    }

    @Test
    fun `an issue holds its iid, its key, its values and its links`() {
        val project = ProjectId("P")
        val source = SourceId("github-its")
        val alice = Account.Key(ProviderInstance(Provider.GITHUB, "github.com"), "583231")
        val issue =
            Issue(
                project = project,
                key = Issue.Key(source, "#12"),
                title = "Login fails",
                body = null,
                state = "open",
                statusCategory = StatusCategory.TO_DO,
                present = true,
                author = alice,
                assignees = setOf(alice),
                labels = setOf(Label.Key(source, "ui")),
                milestones = setOf(Milestone.Key(source, "311")),
                sprints = setOf(Sprint.Key(source, "42")),
                externalReferences = setOf(ExternalReference.Key("https://jira.example.org/browse/SHOP-123")),
            )
        assertEquals(Iid.of(project), issue.iid.project)
        assertEquals("1c1b1bdd-a0ac-82fc-9b70-501f9d7d5725", issue.iid.value.toString())
        assertEquals(Issue.Key(source, "#12"), issue.key)
        assertEquals("#12", issue.key.number)
        assertEquals("Login fails", issue.title)
        assertEquals(null, issue.body)
        assertEquals("open", issue.state)
        assertEquals(StatusCategory.TO_DO, issue.statusCategory)
        assertEquals(true, issue.present)
        assertEquals(false, issue.copy(present = false).present)
        assertEquals(alice, issue.author)
        assertEquals(setOf(alice), issue.assignees)
        assertEquals(setOf(Label.Key(source, "ui")), issue.labels)
        assertEquals(setOf(Milestone.Key(source, "311")), issue.milestones)
        assertEquals(setOf(Sprint.Key(source, "42")), issue.sprints)
        assertEquals(setOf(ExternalReference.Key("https://jira.example.org/browse/SHOP-123")), issue.externalReferences)
    }

    @Test
    fun `the constants of LEG-2 name the exact spelling of the missing attributes`() {
        assertEquals(CanonicalAttribute("created time"), Issue.CREATED_TIME)
        assertEquals(CanonicalAttribute("closed time"), Issue.CLOSED_TIME)
        assertEquals(CanonicalAttribute("updated time"), Issue.UPDATED_TIME)
        assertEquals(CanonicalAttribute("web URL"), Issue.WEB_URL)
    }
}
