package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class LabelTest {
    @Test
    fun `a label key holds its source and name and has the kind label`() {
        val sourceId = SourceId("github-its")
        val key = Label.Key(sourceId, "bug")
        assertEquals(sourceId, key.sourceId)
        assertEquals("bug", key.name)
        assertEquals(EntityKind.LABEL, key.kind)
    }

    @Test
    fun `a blank name is rejected`() {
        assertFailsWith<IllegalArgumentException> { Label.Key(SourceId("github-its"), " ") }
        assertFailsWith<IllegalArgumentException> { Label.Key(SourceId("github-its"), "") }
    }

    @Test
    fun `a name that is not blank is accepted`() {
        assertEquals("defect", Label.Key(SourceId("github-its"), "defect").name)
    }

    @Test
    fun `two label keys of the same name from two sources are unequal`() {
        assertNotEquals(Label.Key(SourceId("github-its"), "bug"), Label.Key(SourceId("gitlab-its"), "bug"))
    }

    @Test
    fun `two label keys of one source and name are equal`() {
        assertEquals(Label.Key(SourceId("github-its"), "bug"), Label.Key(SourceId("github-its"), "bug"))
    }

    @Test
    fun `a label holds its iid, its key and its values`() {
        val project = ProjectId("P")
        val label = Label(project, Label.Key(SourceId("github-its"), "bug"), "d73a4a", "Something is broken", true)
        assertEquals(Iid.of(project), label.iid.project)
        assertEquals("bug", label.key.name)
        assertEquals("d73a4a", label.color)
        assertEquals("Something is broken", label.description)
        assertEquals(true, label.present)
    }
}
