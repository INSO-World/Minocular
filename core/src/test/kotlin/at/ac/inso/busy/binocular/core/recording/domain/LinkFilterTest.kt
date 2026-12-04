package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class LinkFilterTest {
    @Test
    fun `a link type with a member is rejected`() {
        val sprint = TestKey(EntityKind.SPRINT, "4711")
        assertFailsWith<IllegalArgumentException> { LinkFilter(CanonicalAttribute("planned in", Member.Entity(sprint)), sprint) }
    }

    @Test
    fun `the filter keeps its link type and its target`() {
        val sprint = TestKey(EntityKind.SPRINT, "4711")
        val linkType = CanonicalAttribute("planned in")
        val filter = LinkFilter(linkType, sprint)
        assertEquals(linkType, filter.linkType)
        assertEquals(sprint, filter.target)
        assertNotEquals(LinkFilter(CanonicalAttribute("blocked by"), sprint), filter)
        assertNotEquals(LinkFilter(linkType, TestKey(EntityKind.SPRINT, "4712")), filter)
    }
}
