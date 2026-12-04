package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AttributeTest {
    @Test
    fun `a canonical attribute differs from a provider attribute of the same name`() {
        assertNotEquals<Attribute>(CanonicalAttribute("status"), ProviderAttribute("status"))
        assertNotEquals<Attribute>(CanonicalAttribute("status"), CanonicalAttribute("state"))
        assertNotEquals(ProviderAttribute("status"), ProviderAttribute("jira:status"))
    }

    @Test
    fun `a blank canonical name is rejected`() {
        assertFailsWith<IllegalArgumentException> { CanonicalAttribute("") }
        assertFailsWith<IllegalArgumentException> { CanonicalAttribute(" ") }
    }

    @Test
    fun `a blank provider name is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProviderAttribute("") }
        assertFailsWith<IllegalArgumentException> { ProviderAttribute(" ") }
    }

    @Test
    fun `an attribute reads its name and its member back`() {
        val label = Member.Entity(TestKey(EntityKind.LABEL, "bug"))
        assertEquals("labelled", CanonicalAttribute("labelled", label).name)
        assertEquals(label, CanonicalAttribute("labelled", label).member)
        assertNull(CanonicalAttribute("status").member)
        assertEquals("jira:Labels", ProviderAttribute("jira:Labels", label).name)
        assertEquals(label, ProviderAttribute("jira:Labels", label).member)
        assertNull(ProviderAttribute("jira:status").member)
    }

    @Test
    fun `a member may be a text such as the path of a conflicting file`() {
        val path = Member.Text("src/Main.kt")
        val conflicting = CanonicalAttribute("conflicting file", path)
        assertEquals(path, conflicting.member)
        assertNotEquals(CanonicalAttribute("conflicting file", Member.Text("README.md")), conflicting)
    }

    @Test
    fun `an empty text member is rejected`() {
        assertFailsWith<IllegalArgumentException> { Member.Text("") }
    }
}
