package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Provider
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ChangeRequestTest {
    @Test
    fun `a change request key holds its source and number and has the kind change request`() {
        val sourceId = SourceId("gitlab-its")
        val key = ChangeRequest.Key(sourceId, "!214")
        assertEquals(sourceId, key.sourceId)
        assertEquals("!214", key.number)
        assertEquals(EntityKind.CHANGE_REQUEST, key.kind)
    }

    @Test
    fun `a blank number is rejected`() {
        assertFailsWith<IllegalArgumentException> { ChangeRequest.Key(SourceId("gitlab-its"), " ") }
        assertFailsWith<IllegalArgumentException> { ChangeRequest.Key(SourceId("gitlab-its"), "") }
    }

    @Test
    fun `a number that is not blank is accepted`() {
        assertEquals("215", ChangeRequest.Key(SourceId("github-its"), "215").number)
    }

    @Test
    fun `two change request keys of the same number from two sources are unequal`() {
        assertNotEquals(
            ChangeRequest.Key(SourceId("gitlab-its"), "!214"),
            ChangeRequest.Key(SourceId("github-its"), "!214"),
        )
    }

    @Test
    fun `two change request keys of one source and number are equal`() {
        assertEquals(ChangeRequest.Key(SourceId("gitlab-its"), "!214"), ChangeRequest.Key(SourceId("gitlab-its"), "!214"))
    }

    @Test
    fun `a change request holds its iid, its key, its values and its links`() {
        val project = ProjectId("P")
        val source = SourceId("gitlab-its")
        val bob = Account.Key(ProviderInstance(Provider.GITLAB, "gitlab.example.org"), "42")
        val request =
            ChangeRequest(
                project = project,
                key = ChangeRequest.Key(source, "!214"),
                title = "Fix the login",
                body = "Closes #12",
                state = "opened",
                present = true,
                hasConflicts = true,
                conflictingFiles = setOf("src/Main.kt"),
                author = bob,
                assignees = setOf(bob),
                labels = setOf(Label.Key(source, "bug")),
                commits = setOf(Commit.Key("abc123")),
                closes = setOf(Issue.Key(source, "#12")),
            )
        assertEquals(Iid.of(project), request.iid.project)
        assertEquals(ChangeRequest.Key(source, "!214"), request.key)
        assertEquals("Fix the login", request.title)
        assertEquals("Closes #12", request.body)
        assertEquals("opened", request.state)
        assertEquals(true, request.present)
        assertEquals(false, request.copy(present = false).present)
        assertEquals(true, request.hasConflicts)
        assertEquals(false, request.copy(hasConflicts = false).hasConflicts)
        assertEquals(setOf("src/Main.kt"), request.conflictingFiles)
        assertEquals(bob, request.author)
        assertEquals(setOf(bob), request.assignees)
        assertEquals(setOf(Label.Key(source, "bug")), request.labels)
        assertEquals(setOf(Commit.Key("abc123")), request.commits)
        assertEquals(setOf(Issue.Key(source, "#12")), request.closes)
    }

    @Test
    fun `the constants of LEG-2 name the exact spelling of the missing attributes`() {
        assertEquals(CanonicalAttribute("created time"), ChangeRequest.CREATED_TIME)
        assertEquals(CanonicalAttribute("closed time"), ChangeRequest.CLOSED_TIME)
        assertEquals(CanonicalAttribute("updated time"), ChangeRequest.UPDATED_TIME)
        assertEquals(CanonicalAttribute("web URL"), ChangeRequest.WEB_URL)
        assertEquals(CanonicalAttribute("source Ref"), ChangeRequest.SOURCE_REF)
        assertEquals(CanonicalAttribute("target Ref"), ChangeRequest.TARGET_REF)
    }
}
