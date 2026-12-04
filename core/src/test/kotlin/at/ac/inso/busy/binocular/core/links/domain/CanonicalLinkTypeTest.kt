package at.ac.inso.busy.binocular.core.links.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CanonicalLinkTypeTest {
    @Test
    fun `the canonical link types hold the labels of the domain model`() {
        assertEquals(
            listOf(
                "closes",
                "contains",
                "runs for",
                "mentions",
                "blocks",
                "duplicates",
                "relates to",
                "renamed to",
                "authored by",
                "changed in",
                "labelled",
                "assigned to",
                "part of",
                "result of",
                "targets",
                "planned in",
                "of",
                "on",
                "points at",
                "old content",
                "new content",
            ),
            CanonicalLinkType.entries.map { it.label },
        )
    }

    @Test
    fun `a canonical link type is a link type with its label`() {
        val type: LinkType = CanonicalLinkType.MENTIONS
        assertEquals("mentions", type.label)
    }
}
