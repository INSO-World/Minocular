package at.ac.inso.busy.binocular.core.links.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ProviderLinkTypeTest {
    @Test
    fun `a provider link type is a link type with the label the provider names`() {
        val type: LinkType = ProviderLinkType("jira:Blocks")
        assertEquals("jira:Blocks", type.label)
    }

    @Test
    fun `a blank label is rejected`() {
        assertFailsWith<IllegalArgumentException> { ProviderLinkType("") }
        assertFailsWith<IllegalArgumentException> { ProviderLinkType(" ") }
    }

    @Test
    fun `two provider link types of the same label are equal and of another label unequal`() {
        val type = ProviderLinkType("jira:Blocks")
        assertEquals(ProviderLinkType("jira:Blocks"), type)
        assertEquals(ProviderLinkType("jira:Blocks").hashCode(), type.hashCode())
        assertNotEquals(ProviderLinkType("jira:Duplicates"), type)
        assertNotEquals<Any>(type, "jira:Blocks")
    }
}
