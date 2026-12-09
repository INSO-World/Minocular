package at.ac.inso.busy.binocular.core.project.domain

import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

/**
 * The expected iids come from this Python implementation of ADR 0008, decision 4, which shares no code with `Iid`:
 *
 * ```python
 * import hashlib, struct
 *
 * def sha256(*parts):
 *     return hashlib.sha256(b"".join(struct.pack(">I", len(p.encode())) + p.encode() for p in parts)).digest()
 *
 * def iid(project, kind=None, *key):
 *     rest = sha256("entity", project, kind, *key)[6:16] if kind else bytes(10)
 *     b = bytearray(sha256("project", project)[:6] + rest)
 *     b[6], b[8] = b[6] & 0x0F | 0x80, b[8] & 0x3F | 0x80
 *     h = b.hex()
 *     return "-".join([h[:8], h[8:12], h[12:16], h[16:20], h[20:]])
 *
 * print(iid("P"), iid("Q"), iid("P", "COMMIT", "abc123"), iid("Q", "COMMIT", "abc123"), iid("P", "ISSUE", "github-its", "#12"))
 * ```
 */
class IidTest {
    private val p = ProjectId("P")
    private val q = ProjectId("Q")

    @Test
    fun `the iid of project P holds the project prefix and zeros`() {
        assertEquals("1c1b1bdd-a0ac-8000-8000-000000000000", Iid.of(p).value.toString())
        assertEquals("ab576b15-c955-8000-8000-000000000000", Iid.of(q).value.toString())
    }

    @Test
    fun `the iid of an entity is derived from the project, the kind and the parts of the key`() {
        assertEquals("1c1b1bdd-a0ac-85cd-b11f-ef6a9369a6e3", Iid.of(p, "COMMIT", listOf("abc123")).value.toString())
        assertEquals("ab576b15-c955-8733-a3cc-d34060e5a115", Iid.of(q, "COMMIT", listOf("abc123")).value.toString())
        assertEquals("1c1b1bdd-a0ac-82fc-9b70-501f9d7d5725", Iid.of(p, "ISSUE", listOf("github-its", "#12")).value.toString())
    }

    @Test
    fun `every iid is a uuid of version 8 and of the variant of rfc 9562`() {
        listOf(Iid.of(p), Iid.of(p, "COMMIT", listOf("abc123"))).forEach {
            assertEquals(8, it.value.version())
            assertEquals(2, it.value.variant())
        }
    }

    @Test
    fun `the iid of an entity names the iid of its project`() {
        assertEquals(Iid.of(p), Iid.of(p, "COMMIT", listOf("abc123")).project)
        assertEquals(Iid.of(q), Iid.of(q, "ISSUE", listOf("github-its", "#12")).project)
        assertEquals(Iid.of(p), Iid.of(p).project)
    }

    @Test
    fun `one key of two kinds gives two iids`() {
        assertNotEquals(Iid.of(p, "COMMIT", listOf("9f2e41")), Iid.of(p, "BLOB", listOf("9f2e41")))
    }

    @Test
    fun `the parts of a key keep their bounds`() {
        assertNotEquals(Iid.of(p, "FILE", listOf("ab", "c")), Iid.of(p, "FILE", listOf("a", "bc")))
    }

    @Test
    fun `the encoding of the parts is the example of adr 0008`() {
        // The iid and the value digest of a Reference both use the encoding, so the bytes are frozen for v1.0.
        assertEquals("0000000161000000026263", HexFormat.of().formatHex(Iid.encodeParts(listOf("a", "bc"))))
        assertEquals("0000000261620000000163", HexFormat.of().formatHex(Iid.encodeParts(listOf("ab", "c"))))
    }

    @Test
    fun `a part with a lone half of a utf-16 character pair is rejected`() {
        assertFailsWith<IllegalArgumentException> { Iid.of(p, "LABEL", listOf("bug\uD83D")) }
        assertFailsWith<IllegalArgumentException> { Iid.encodeParts(listOf("ok", "\uDE00")) }
    }

    @Test
    fun `a part with a whole utf-16 character pair is accepted`() {
        assertEquals("00000004f09f9880", HexFormat.of().formatHex(Iid.encodeParts(listOf("\uD83D\uDE00"))))
    }
}
