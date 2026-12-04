package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class BlobTest {
    private val project = ProjectId("P")
    private val key = Blob.Key("9f2e41")

    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun `a blob holds its key and its content`() {
        val blob = Blob(project, key, bytes(1, 2, 3))
        assertEquals(key, blob.key)
        assertContentEquals(bytes(1, 2, 3), blob.content())
        assertEquals(Iid.of(project), blob.iid.project)
        assertNotEquals(Blob(ProjectId("Q"), key, bytes(1, 2, 3)), blob)
    }

    @Test
    fun `a blob with no content is allowed`() {
        assertContentEquals(ByteArray(0), Blob(project, key, ByteArray(0)).content())
    }

    @Test
    fun `a blob copies its content in and out`() {
        val source = bytes(1, 2, 3)
        val blob = Blob(project, key, source)
        source[0] = 9
        assertContentEquals(bytes(1, 2, 3), blob.content())
        assertEquals(Blob(project, key, bytes(1, 2, 3)), blob)
        blob.content()[0] = 9
        assertContentEquals(bytes(1, 2, 3), blob.content())
        assertEquals(Blob(project, key, bytes(1, 2, 3)), blob)
    }

    @Test
    fun `two blobs with one key and the same bytes are equal with the same hash code`() {
        assertEquals(Blob(project, key, bytes(1, 2)), Blob(project, Blob.Key("9f2e41"), bytes(1, 2)))
        assertEquals(Blob(project, key, bytes(1, 2)).hashCode(), Blob(project, key, bytes(1, 2)).hashCode())
    }

    @Test
    fun `two blobs with different keys are unequal`() {
        assertNotEquals(Blob(project, key, bytes(1, 2)), Blob(project, Blob.Key("b71c03"), bytes(1, 2)))
        assertNotEquals(Blob(project, key, bytes(1, 2)).hashCode(), Blob(project, Blob.Key("b71c03"), bytes(1, 2)).hashCode())
        assertNotEquals<Any>(Blob(project, key, bytes(1, 2)), "9f2e41")
    }

    @Test
    fun `two blobs with different content are unequal`() {
        assertNotEquals(Blob(project, key, bytes(1, 2)), Blob(project, key, bytes(1, 3)))
        assertNotEquals(Blob(project, key, bytes(1, 2)).hashCode(), Blob(project, key, bytes(1, 3)).hashCode())
    }

    @Test
    fun `a blob key holds its hash and has the kind blob`() {
        val key = Blob.Key("9f2e41")
        assertEquals("9f2e41", key.hash)
        assertEquals(EntityKind.BLOB, key.kind)
    }

    @Test
    fun `a hash that is not hexadecimal is rejected`() {
        assertFailsWith<IllegalArgumentException> { Blob.Key("") }
        assertFailsWith<IllegalArgumentException> { Blob.Key(" ") }
        assertFailsWith<IllegalArgumentException> { Blob.Key("abc123 ") }
        assertFailsWith<IllegalArgumentException> { Blob.Key("xyz") }
    }

    @Test
    fun `a hash is stored in lowercase`() {
        assertEquals("abc123", Blob.Key("ABC123").hash)
        assertEquals(Blob.Key("abc123"), Blob.Key("ABC123"))
    }

    @Test
    fun `two blob keys of one hash are equal`() {
        assertEquals(Blob.Key("9f2e41"), Blob.Key("9f2e41"))
        assertEquals(Blob.Key("9f2e41").hashCode(), Blob.Key("9f2e41").hashCode())
    }

    @Test
    fun `two blob keys of other hashes are unequal`() {
        assertNotEquals(Blob.Key("b71c03"), Blob.Key("9f2e41"))
        assertNotEquals<Any>(Blob.Key("9f2e41"), "9f2e41")
    }
}
