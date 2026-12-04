package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class KeyPageTest {
    @Test
    fun `the page keeps its keys and its cursor`() {
        val keys = listOf(TestKey(EntityKind.ISSUE, "SHOP-123"), TestKey(EntityKind.ISSUE, "SHOP-124"))
        val page = KeyPage(keys, ListCursor("2026-11-03T09:12Z|SHOP-124"))
        assertEquals(keys, page.keys)
        assertEquals(ListCursor("2026-11-03T09:12Z|SHOP-124"), page.next)
    }

    @Test
    fun `the last page has no cursor`() {
        val keys = listOf(TestKey(EntityKind.ISSUE, "SHOP-123"))
        val page = KeyPage(keys, null)
        assertNull(page.next)
        assertEquals(keys, page.keys)
        assertNotEquals(KeyPage(keys, ListCursor("2026-11-03T09:12Z|SHOP-124")), page)
        assertNotEquals(KeyPage(emptyList(), null), page)
    }
}
