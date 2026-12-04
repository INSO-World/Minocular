package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ListCursorTest {
    @Test
    fun `a blank value is rejected`() {
        assertFailsWith<IllegalArgumentException> { ListCursor("") }
        assertFailsWith<IllegalArgumentException> { ListCursor("  ") }
    }

    @Test
    fun `the cursor keeps its value`() {
        assertEquals("2026-11-03T09:12Z|SHOP-123", ListCursor("2026-11-03T09:12Z|SHOP-123").value)
    }
}
