package at.ac.inso.busy.binocular.core.vcs.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class CommitStubTest {
    private val commit = Commit.Key("abc123")

    private val parents = listOf(Commit.Key("9f2e41"))

    @Test
    fun `a commit stub holds its commit and its parent commits`() {
        val stub = CommitStub(commit, parents)
        assertEquals(commit, stub.commit)
        assertEquals(parents, stub.parents)
    }

    @Test
    fun `a commit stub without a parent commit is accepted`() {
        val stub = CommitStub(commit, emptyList())
        assertEquals(commit, stub.commit)
        assertEquals(emptyList<Commit.Key>(), stub.parents)
    }

    @Test
    fun `two commit stubs of one commit and one parent commit are equal`() {
        assertEquals(CommitStub(commit, parents), CommitStub(commit, parents))
        assertEquals(CommitStub(commit, parents).hashCode(), CommitStub(commit, parents).hashCode())
    }

    @Test
    fun `two commit stubs of another commit or other parent commits are unequal`() {
        val stub = CommitStub(commit, parents)
        assertNotEquals(CommitStub(Commit.Key("def456"), parents), stub)
        assertNotEquals(CommitStub(commit, listOf(Commit.Key("9f2e41"), Commit.Key("b71c03"))), stub)
        assertNotEquals(CommitStub(commit, emptyList()), stub)
        assertNotEquals<Any>(stub, "abc123")
    }
}
