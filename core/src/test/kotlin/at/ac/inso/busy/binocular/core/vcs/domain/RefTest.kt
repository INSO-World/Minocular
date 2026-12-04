package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class RefTest {
    private val project = ProjectId("P")
    private val sourceId = SourceId("binocular-git")
    private val commit = Commit.Key("abc123")

    @Test
    fun `a branch and a tag hold their key and the commit they point at`() {
        val branch: Ref = Branch(project, Branch.Key(sourceId, "main"), commit)
        val tag: Ref = Tag(project, Tag.Key(sourceId, "v1"), commit)
        assertEquals(listOf("main", "v1"), listOf(branch, tag).map { it.key.name })
        assertEquals(listOf(EntityKind.BRANCH, EntityKind.TAG), listOf(branch, tag).map { it.key.kind })
        listOf(branch, tag).forEach {
            assertEquals(sourceId, it.key.sourceId)
            assertEquals(commit, it.pointsAt)
            assertEquals(Iid.of(project), it.iid.project)
        }
    }

    @Test
    fun `a branch and a tag with one name are two refs`() {
        val branch = Branch.Key(sourceId, "v1")
        val tag = Tag.Key(sourceId, "v1")
        assertNotEquals<Ref.Key>(branch, tag)
        assertNotEquals(Branch(project, branch, commit).iid, Tag(project, tag, commit).iid)
    }

    @Test
    fun `a blank name is rejected`() {
        assertFailsWith<IllegalArgumentException> { Branch.Key(sourceId, " ") }
        assertFailsWith<IllegalArgumentException> { Tag.Key(sourceId, " ") }
    }
}
