package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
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

class NoteTest {
    @Test
    fun `a note key holds its source and provider id and has the kind note`() {
        val sourceId = SourceId("gitlab-its")
        val key = Note.Key(sourceId, "9001")
        assertEquals(sourceId, key.sourceId)
        assertEquals("9001", key.providerId)
        assertEquals(EntityKind.NOTE, key.kind)
    }

    @Test
    fun `a blank provider id is rejected`() {
        assertFailsWith<IllegalArgumentException> { Note.Key(SourceId("gitlab-its"), " ") }
        assertFailsWith<IllegalArgumentException> { Note.Key(SourceId("gitlab-its"), "") }
    }

    @Test
    fun `a provider id that is not blank is accepted`() {
        assertEquals("9002", Note.Key(SourceId("gitlab-its"), "9002").providerId)
    }

    @Test
    fun `two note keys of the same provider id from two sources are unequal`() {
        assertNotEquals(Note.Key(SourceId("gitlab-its"), "9001"), Note.Key(SourceId("github-its"), "9001"))
    }

    @Test
    fun `two note keys of one source and provider id are equal`() {
        assertEquals(Note.Key(SourceId("gitlab-its"), "9001"), Note.Key(SourceId("gitlab-its"), "9001"))
    }

    private val gitlab = SourceId("gitlab-its")
    private val bob = Account.Key(ProviderInstance(Provider.GITLAB, "gitlab.example.org"), "42")

    private fun note(
        onIssue: Issue.Key?,
        onChangeRequest: ChangeRequest.Key?,
    ) = Note(
        ProjectId("P"),
        Note.Key(gitlab, "9101"),
        "added ~bug label",
        true,
        true,
        bob,
        onIssue,
        onChangeRequest,
    )

    @Test
    fun `a system note on an issue holds its body, its author and its issue`() {
        val note = note(Issue.Key(gitlab, "#12"), null)
        assertEquals(ProjectId("P"), note.project)
        assertEquals(Note.Key(gitlab, "9101"), note.key)
        assertEquals("added ~bug label", note.body)
        assertEquals(true, note.system)
        assertEquals(true, note.present)
        assertEquals(bob, note.author)
        assertEquals(Issue.Key(gitlab, "#12"), note.onIssue)
        assertEquals(null, note.onChangeRequest)
    }

    @Test
    fun `a note on a change request holds its change request`() {
        assertEquals(ChangeRequest.Key(gitlab, "!214"), note(null, ChangeRequest.Key(gitlab, "!214")).onChangeRequest)
    }

    @Test
    fun `a note on an issue and on a change request is rejected`() {
        assertFailsWith<IllegalArgumentException> { note(Issue.Key(gitlab, "#12"), ChangeRequest.Key(gitlab, "!214")) }
    }

    @Test
    fun `the constants of LEG-2 name the exact spelling of the missing attributes`() {
        assertEquals(CanonicalAttribute("created time"), Note.CREATED_TIME)
        assertEquals(CanonicalAttribute("updated time"), Note.UPDATED_TIME)
    }
}
