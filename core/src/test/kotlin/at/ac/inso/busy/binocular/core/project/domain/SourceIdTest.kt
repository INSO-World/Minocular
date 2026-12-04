package at.ac.inso.busy.binocular.core.project.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SourceIdTest {
    @Test
    fun `an empty value is rejected`() {
        assertFailsWith<IllegalArgumentException> { SourceId("") }
    }

    @Test
    fun `a blank value is rejected`() {
        assertFailsWith<IllegalArgumentException> { SourceId("  ") }
    }

    @Test
    fun `the id keeps its value`() {
        assertEquals("backend-git", SourceId("backend-git").value)
    }
}
