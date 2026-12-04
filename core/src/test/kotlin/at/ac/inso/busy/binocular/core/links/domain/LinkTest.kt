package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class LinkTest {
    private val commit = TestKey(EntityKind.COMMIT, "abc123")

    private val issue = TestKey(EntityKind.ISSUE, "SHOP-123")

    private val url = "https://gitlab.example.org/team/app/-/issues/12"

    private fun link(
        from: EntityKey = commit,
        type: LinkType = CanonicalLinkType.BLOCKS,
        target: LinkTarget = LinkTarget.Resolved(issue),
        origin: LinkOrigin = LinkOrigin.REPORTED,
        keyword: String? = null,
    ) = Link(from, type, target, origin, keyword)

    @Test
    fun `a link to an entity holds every property`() {
        val link = link()
        assertEquals(commit, link.from)
        assertEquals(CanonicalLinkType.BLOCKS, link.type)
        assertEquals(LinkTarget.Resolved(issue), link.target)
        assertEquals(LinkOrigin.REPORTED, link.origin)
        assertNull(link.keyword)
    }

    @Test
    fun `a link to an unresolved target holds the target that core resolves later`() {
        val target = MentionTarget.Number(SourceId("gitlab-its"), "12")
        val link = link(type = CanonicalLinkType.MENTIONS, target = LinkTarget.Unresolved(target), origin = LinkOrigin.DERIVED)
        assertEquals(LinkTarget.Unresolved(target), link.target)
        assertEquals("12", ((link.target as LinkTarget.Unresolved).target as MentionTarget.Number).number)
    }

    @Test
    fun `a link to an external reference holds the external reference`() {
        val link = link(target = LinkTarget.External(ExternalReference.Key(url)))
        assertEquals(ExternalReference.Key(url), (link.target as LinkTarget.External).reference)
    }

    @Test
    fun `a mentions link keeps its keyword`() {
        val link = link(type = CanonicalLinkType.MENTIONS, origin = LinkOrigin.DERIVED, keyword = "fixes")
        assertEquals("fixes", link.keyword)
    }

    @Test
    fun `a keyword on another link type is rejected`() {
        assertFailsWith<IllegalArgumentException> { link(keyword = "fixes") }
        assertFailsWith<IllegalArgumentException> { link(type = ProviderLinkType("jira:Blocks"), keyword = "fixes") }
    }

    @Test
    fun `a blank keyword of a mentions link is rejected`() {
        assertFailsWith<IllegalArgumentException> { link(type = CanonicalLinkType.MENTIONS, keyword = "") }
        assertFailsWith<IllegalArgumentException> { link(type = CanonicalLinkType.MENTIONS, keyword = " ") }
    }

    @Test
    fun `a link that differs in one property is unequal`() {
        val base = link()
        val others =
            listOf(
                link(from = TestKey(EntityKind.COMMIT, "def456")),
                link(type = CanonicalLinkType.DUPLICATES),
                link(target = LinkTarget.Resolved(commit)),
                link(origin = LinkOrigin.DERIVED),
            )
        others.forEach { other ->
            assertNotEquals(other, base)
        }
    }

    @Test
    fun `a keyword makes the link unequal`() {
        val withoutKeyword = link(type = CanonicalLinkType.MENTIONS, origin = LinkOrigin.DERIVED)
        val withKeyword = link(type = CanonicalLinkType.MENTIONS, origin = LinkOrigin.DERIVED, keyword = "fixes")
        assertNotEquals(withKeyword, withoutKeyword)
    }

    @Test
    fun `a link is unequal to a string`() {
        assertNotEquals<Any>(link(), "abc123")
    }
}
