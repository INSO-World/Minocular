package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class FileTest {
    private val sourceId = SourceId("binocular-git")

    @Test
    fun `a file key holds its source and path and has the kind file`() {
        val key = File.Key(sourceId, "src/Main.kt")
        assertEquals(sourceId, key.sourceId)
        assertEquals("src/Main.kt", key.path)
        assertEquals(EntityKind.FILE, key.kind)
    }

    @Test
    fun `an empty path is rejected and a path of spaces is accepted`() {
        assertFailsWith<IllegalArgumentException> { File.Key(sourceId, "") }
        assertEquals(" ", File.Key(sourceId, " ").path)
    }

    @Test
    fun `two file keys of one source and path are equal`() {
        assertEquals(File.Key(sourceId, "src/Main.kt"), File.Key(sourceId, "src/Main.kt"))
        assertEquals(File.Key(sourceId, "src/Main.kt").hashCode(), File.Key(sourceId, "src/Main.kt").hashCode())
    }

    @Test
    fun `two file keys of other sources or paths are unequal`() {
        assertNotEquals(File.Key(SourceId("other-git"), "src/Main.kt"), File.Key(sourceId, "src/Main.kt"))
        assertNotEquals(File.Key(sourceId, "src/App.kt"), File.Key(sourceId, "src/Main.kt"))
        assertNotEquals<Any>(File.Key(sourceId, "src/Main.kt"), "src/Main.kt")
    }

    @Test
    fun `a file holds its iid, its key and the files that a rename joins it to`() {
        val project = ProjectId("P")
        val app = File.Key(sourceId, "src/App.kt")
        val main = File.Key(sourceId, "src/Main.kt")
        val file = File(project, app, renamedTo = setOf(main))
        assertEquals(Iid.of(project), file.iid.project)
        assertEquals(app, file.key)
        assertEquals(setOf(main), file.renamedTo)
    }

    @Test
    fun `the constant of LEG-2 names the exact spelling of the missing attribute`() {
        assertEquals(CanonicalAttribute("web URL"), File.WEB_URL)
    }
}
