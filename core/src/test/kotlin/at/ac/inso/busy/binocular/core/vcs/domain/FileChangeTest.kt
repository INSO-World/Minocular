package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class FileChangeTest {
    private val file = File.Key(SourceId("binocular-backend"), "src/Main.kt")

    @Test
    fun `a file change key holds its source commit, its target commit and its file and has the kind file change`() {
        val key = FileChange.Key(Commit.Key("c1"), Commit.Key("c2"), file)
        assertEquals(Commit.Key("c1"), key.source)
        assertEquals(Commit.Key("c2"), key.target)
        assertEquals(file, key.file)
        assertEquals(EntityKind.FILE_CHANGE, key.kind)
    }

    @Test
    fun `file changes with a different source or target commit have unequal keys`() {
        assertNotEquals(FileChange.Key(Commit.Key("c1"), Commit.Key("c2"), file), FileChange.Key(Commit.Key("c1"), Commit.Key("c3"), file))
        assertNotEquals(FileChange.Key(Commit.Key("c1"), Commit.Key("c2"), file), FileChange.Key(Commit.Key("c1b"), Commit.Key("c2"), file))
    }

    @Test
    fun `the parts of a key without a source commit hold the empty text in its place`() {
        assertEquals(listOf("", "c1", "binocular-backend", "src/Main.kt"), FileChange.Key(null, Commit.Key("c1"), file).canonicalParts)
    }

    @Test
    fun `the iid of a File change follows the part order source commit target commit file`() {
        val project = ProjectId("P")
        val change =
            FileChange(
                project = project,
                key = FileChange.Key(Commit.Key("c1"), Commit.Key("c2"), file),
                oldPath = null,
                newPath = "src/Main.kt",
                kindOfChange = FileChange.KindOfChange.ADDED,
                oldBlob = null,
                newBlob = Blob.Key("b71c03"),
                renameSetting = null,
            )
        assertEquals("1c1b1bdd-a0ac-817e-b96d-3817e28f62d8", change.iid.value.toString())
        val root =
            FileChange(
                project = project,
                key = FileChange.Key(null, Commit.Key("c1"), file),
                oldPath = null,
                newPath = "src/Main.kt",
                kindOfChange = FileChange.KindOfChange.ADDED,
                oldBlob = null,
                newBlob = Blob.Key("b71c03"),
                renameSetting = null,
            )
        assertEquals("1c1b1bdd-a0ac-8a74-b614-7ced6567bd8c", root.iid.value.toString())
    }

    @Test
    fun `a renamed file change holds its paths, its kind of change, its blobs and its rename setting`() {
        val project = ProjectId("P")
        val change =
            FileChange(
                project = project,
                key = FileChange.Key(Commit.Key("c1"), Commit.Key("c2"), file),
                oldPath = "src/App.kt",
                newPath = "src/Main.kt",
                kindOfChange = FileChange.KindOfChange.RENAMED,
                oldBlob = Blob.Key("9f2e41"),
                newBlob = Blob.Key("b71c03"),
                renameSetting = "50%",
            )
        assertEquals(Iid.of(project), change.iid.project)
        assertEquals("src/App.kt", change.oldPath)
        assertEquals("src/Main.kt", change.newPath)
        assertEquals(FileChange.KindOfChange.RENAMED, change.kindOfChange)
        assertEquals(Blob.Key("9f2e41"), change.oldBlob)
        assertEquals(Blob.Key("b71c03"), change.newBlob)
        assertEquals("50%", change.renameSetting)
    }
}
