package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IndexingRunIdTest {
    @Test
    fun `a blank value is rejected`() {
        assertFailsWith<IllegalArgumentException> { IndexingRunId("") }
        assertFailsWith<IllegalArgumentException> { IndexingRunId("  ") }
    }

    @Test
    fun `the id keeps its value`() {
        assertEquals("R7", IndexingRunId("R7").value)
    }
}
