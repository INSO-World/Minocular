package at.ac.inso.busy.binocular.core.project.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProjectIdTest {
    @Test
    fun `an empty value is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProjectId("") }
    }

    @Test
    fun `a blank value is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProjectId("  ") }
    }

    @Test
    fun `the id keeps its value`() {
        assertEquals("P", ProjectId("P").value)
    }
}
