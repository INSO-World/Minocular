package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProviderStatementIdTest {
    @Test
    fun `a blank value is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProviderStatementId("") }
        assertFailsWith<IllegalArgumentException> { ProviderStatementId("  ") }
    }

    @Test
    fun `the id keeps its value`() {
        assertEquals("10023", ProviderStatementId("10023").value)
    }
}
