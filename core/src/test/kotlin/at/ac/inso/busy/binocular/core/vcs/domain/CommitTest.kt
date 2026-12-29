package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class CommitTest {
    @Test
    fun `a commit key holds its hash and has the kind commit`() {
        val key = Commit.Key("abc123")
        assertEquals("abc123", key.hash)
        assertEquals(EntityKind.COMMIT, key.kind)
    }

    @Test
    fun `a hash that is not hexadecimal is rejected`() {
        assertFailsWith<IllegalArgumentException> { Commit.Key("") }
        assertFailsWith<IllegalArgumentException> { Commit.Key(" ") }
        assertFailsWith<IllegalArgumentException> { Commit.Key("abc123 ") }
        assertFailsWith<IllegalArgumentException> { Commit.Key("g") }
        assertFailsWith<IllegalArgumentException> { Commit.Key(":") }
    }

    @Test
    fun `a hash is stored in lowercase`() {
        assertEquals("0123456789abcdef", Commit.Key("0123456789ABCDEF").hash)
        assertEquals(Commit.Key("abc123"), Commit.Key("ABC123"))
    }

    @Test
    fun `two commit keys of one hash are equal`() {
        assertEquals(Commit.Key("abc123"), Commit.Key("abc123"))
        assertEquals(Commit.Key("abc123").hashCode(), Commit.Key("abc123").hashCode())
    }

    @Test
    fun `two commit keys of other hashes are unequal`() {
        assertNotEquals(Commit.Key("def456"), Commit.Key("abc123"))
        assertNotEquals<Any>(Commit.Key("abc123"), "abc123")
    }

    @Test
    fun `a commit holds its iid, its key, its values and its links`() {
        val project = ProjectId("P")
        val commit =
            Commit(
                project = project,
                key = Commit.Key("abc123"),
                message = "fixes #12",
                authorName = "Alice",
                authorEmail = "Alice@Example.org",
                authorDate = Instant.parse("2026-11-19T14:00:00.000Z"),
                authorUtcOffset = ZoneOffset.ofHours(1),
                committerName = "Alice",
                committerEmail = "Alice@Example.org",
                committerDate = Instant.parse("2026-11-19T14:00:00.000Z"),
                committerUtcOffset = ZoneOffset.ofHours(1),
                parents = listOf(Commit.Key("9a8b7c")),
                author = Account.Key.git("Alice", "Alice@Example.org"),
            )
        assertEquals(Iid.of(project), commit.iid.project)
        assertEquals("1c1b1bdd-a0ac-85cd-b11f-ef6a9369a6e3", commit.iid.value.toString())
        assertNotEquals(commit.iid, commit.copy(key = Commit.Key("def456")).iid)
        assertEquals(commit.iid, commit.copy(message = "fixes #13").iid)
        assertEquals(Commit.Key("abc123"), commit.key)
        assertEquals("fixes #12", commit.message)
        assertEquals("Alice", commit.authorName)
        assertEquals("Alice@Example.org", commit.authorEmail)
        assertEquals(Instant.parse("2026-11-19T14:00:00.000Z"), commit.authorDate)
        assertEquals(ZoneOffset.ofHours(1), commit.authorUtcOffset)
        assertEquals("Alice", commit.committerName)
        assertEquals("Alice@Example.org", commit.committerEmail)
        assertEquals(Instant.parse("2026-11-19T14:00:00.000Z"), commit.committerDate)
        assertEquals(ZoneOffset.ofHours(1), commit.committerUtcOffset)
        assertEquals(listOf(Commit.Key("9a8b7c")), commit.parents)
        assertEquals(Account.Key.git("Alice", "alice@example.org"), commit.author)
        assertEquals(null, commit.copy(authorDate = null).authorDate)
        assertFailsWith<IllegalArgumentException> { commit.copy(authorDate = commit.authorDate?.plusNanos(1)) }
        assertFailsWith<IllegalArgumentException> { commit.copy(committerDate = commit.committerDate?.plusNanos(1)) }
    }

    @Test
    fun `the constant of LEG-2 names the exact spelling of the missing attribute`() {
        assertEquals(CanonicalAttribute("web URL"), Commit.WEB_URL)
    }
}
