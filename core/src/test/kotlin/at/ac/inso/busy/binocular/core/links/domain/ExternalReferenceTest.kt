package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ExternalReferenceTest {
    private val url = "https://gitlab.example.org/team/app/-/issues/12"

    @Test
    fun `the external reference key holds its url and has the kind external reference`() {
        val key = ExternalReference.Key(url)
        assertEquals(url, key.url)
        assertEquals(EntityKind.EXTERNAL_REFERENCE, key.kind)
    }

    @Test
    fun `a blank url is rejected`() {
        assertFailsWith<IllegalArgumentException> { ExternalReference.Key("") }
        assertFailsWith<IllegalArgumentException> { ExternalReference.Key(" ") }
    }

    @Test
    fun `two external reference keys of the same url are equal and of another url unequal`() {
        val key = ExternalReference.Key(url)
        assertEquals(ExternalReference.Key(url), key)
        assertEquals(ExternalReference.Key(url).hashCode(), key.hashCode())
        assertNotEquals(ExternalReference.Key("https://gitlab.example.org/team/app/-/issues/13"), key)
        assertNotEquals<Any>(key, url)
    }

    @Test
    fun `an external reference holds its iid and its key`() {
        val project = ProjectId("P")
        val reference = ExternalReference(project, ExternalReference.Key(url))
        assertEquals(Iid.of(project), reference.iid.project)
        assertEquals(url, reference.key.url)
    }
}
