package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class LinkTargetTest {
    private val url = "https://gitlab.example.org/team/app/-/issues/12"

    private val issue = TestKey(EntityKind.ISSUE, "SHOP-123")

    private val resolved: LinkTarget = LinkTarget.Resolved(issue)

    private val unresolved: LinkTarget = LinkTarget.Unresolved(MentionTarget.Number(SourceId("gitlab-its"), "12"))

    private val external: LinkTarget = LinkTarget.External(ExternalReference.Key(url))

    @Test
    fun `a resolved target holds the key of the entity`() {
        assertEquals(issue, (resolved as LinkTarget.Resolved).key)
    }

    @Test
    fun `an unresolved target holds the mention target that core resolves later`() {
        val target = unresolved as LinkTarget.Unresolved
        assertEquals(MentionTarget.Number(SourceId("gitlab-its"), "12"), target.target)
        assertEquals("12", (target.target as MentionTarget.Number).number)
    }

    @Test
    fun `an external target holds the external reference of the url`() {
        val target = external as LinkTarget.External
        assertEquals(ExternalReference.Key(url), target.reference)
        assertEquals(url, target.reference.url)
    }

    @Test
    fun `a target that differs in kind or property is unequal`() {
        val others =
            listOf(
                LinkTarget.Resolved(TestKey(EntityKind.ISSUE, "SHOP-124")) as LinkTarget,
                LinkTarget.Unresolved(MentionTarget.Number(SourceId("gitlab-its"), "13")) as LinkTarget,
                LinkTarget.External(ExternalReference.Key("https://gitlab.example.org/team/app/-/issues/13")) as LinkTarget,
            )
        others.forEach { other ->
            assertNotEquals(other, resolved)
        }
        assertNotEquals(unresolved, external)
    }

    @Test
    fun `a link target is unequal to a string`() {
        assertNotEquals<Any>(resolved, "SHOP-123")
    }
}
