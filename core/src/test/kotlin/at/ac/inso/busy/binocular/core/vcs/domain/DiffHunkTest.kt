package at.ac.inso.busy.binocular.core.vcs.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class DiffHunkTest {
    private fun hunk(
        oldStart: Int = 1,
        oldLines: Int = 3,
        newStart: Int = 1,
        newLines: Int = 4
    ) = DiffHunk(oldStart, oldLines, newStart, newLines)

    @Test
    fun `the hunk of the git diff header reads back its four numbers`() {
        val header = hunk()
        assertEquals(1, header.oldStart)
        assertEquals(3, header.oldLines)
        assertEquals(1, header.newStart)
        assertEquals(4, header.newLines)
    }

    @Test
    fun `a hunk with zero start and zero lines is accepted`() {
        val empty = hunk(oldStart = 0, oldLines = 0, newStart = 0, newLines = 0)
        assertEquals(0, empty.oldStart)
        assertEquals(0, empty.oldLines)
        assertEquals(0, empty.newStart)
        assertEquals(0, empty.newLines)
    }

    @Test
    fun `each of the four numbers rejects minus one`() {
        assertFailsWith<IllegalArgumentException> { hunk(oldStart = -1) }
        assertFailsWith<IllegalArgumentException> { hunk(oldLines = -1) }
        assertFailsWith<IllegalArgumentException> { hunk(newStart = -1) }
        assertFailsWith<IllegalArgumentException> { hunk(newLines = -1) }
    }

    @Test
    fun `a hunk with another number is unequal`() {
        val header = hunk()
        assertEquals(DiffHunk(1, 3, 1, 4), header)
        assertEquals(DiffHunk(1, 3, 1, 4).hashCode(), header.hashCode())
        assertNotEquals(hunk(oldStart = 2), header)
        assertNotEquals(hunk(oldLines = 2), header)
        assertNotEquals(hunk(newStart = 2), header)
        assertNotEquals(hunk(newLines = 2), header)
        assertNotEquals<Any>(header, "@@ -1,3 +1,4 @@")
    }
}
