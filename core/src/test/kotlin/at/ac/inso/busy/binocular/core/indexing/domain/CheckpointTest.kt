package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class VcsCheckpointTest {
    private val ref = Branch.Key(SourceId("git-vcs"), "main")

    private val reached = Commit.Key("abc123")

    @Test
    fun `a vcs checkpoint holds its ref and the commit it has reached`() {
        val checkpoint = VcsCheckpoint(ref, reached)
        assertEquals(ref, checkpoint.ref)
        assertEquals(reached, checkpoint.reached)
    }

    @Test
    fun `a vcs checkpoint names the source of its ref`() {
        assertEquals(SourceId("git-vcs"), VcsCheckpoint(ref, reached).sourceId)
        assertEquals<Checkpoint>(VcsCheckpoint(ref, reached), VcsCheckpoint(ref, reached))
    }

    @Test
    fun `two vcs checkpoints of one ref and commit are equal with the same hash code`() {
        assertEquals(VcsCheckpoint(ref, reached), VcsCheckpoint(ref, reached))
        assertEquals(VcsCheckpoint(ref, reached).hashCode(), VcsCheckpoint(ref, reached).hashCode())
    }

    @Test
    fun `a vcs checkpoint that differs in ref or commit is unequal`() {
        val checkpoint = VcsCheckpoint(ref, reached)
        val otherRef = VcsCheckpoint(Branch.Key(SourceId("git-vcs"), "dev"), reached)
        val otherCommit = VcsCheckpoint(ref, Commit.Key("9f2e41"))
        assertNotEquals(otherRef, checkpoint)
        assertNotEquals(otherCommit, checkpoint)
        assertNotEquals<Any>(checkpoint, "abc123")
    }
}

class ItsCheckpointTest {
    private val sourceId = SourceId("gitlab-its")

    private val upTo = Instant.parse("2024-01-01T00:00:00Z")

    @Test
    fun `an its checkpoint holds its source and the point in time it has read up to`() {
        val checkpoint = ItsCheckpoint(sourceId, upTo)
        assertEquals(sourceId, checkpoint.sourceId)
        assertEquals(upTo, checkpoint.upTo)
    }

    @Test
    fun `the point in time is truncated to milliseconds`() {
        val checkpoint = ItsCheckpoint(sourceId, Instant.parse("2024-01-01T00:00:00.123456Z"))
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), checkpoint.upTo)
    }

    @Test
    fun `an its checkpoint shows its values`() {
        assertEquals(
            "ItsCheckpoint(sourceId=SourceId(value=gitlab-its), upTo=2024-01-01T00:00:00Z)",
            ItsCheckpoint(sourceId, upTo).toString(),
        )
    }

    @Test
    fun `two its checkpoints that differ only below the millisecond are equal with the same hash code`() {
        val one = ItsCheckpoint(sourceId, Instant.parse("2024-01-01T00:00:00.123456Z"))
        val other = ItsCheckpoint(sourceId, Instant.parse("2024-01-01T00:00:00.123999Z"))
        assertEquals(other, one)
        assertEquals(other.hashCode(), one.hashCode())
    }

    @Test
    fun `an its checkpoint that differs in source or point in time is unequal with a different hash code`() {
        val checkpoint = ItsCheckpoint(sourceId, upTo)
        val otherSource = ItsCheckpoint(SourceId("github-its"), upTo)
        val otherTime = ItsCheckpoint(sourceId, Instant.parse("2024-06-01T00:00:00Z"))
        assertNotEquals(otherSource, checkpoint)
        assertNotEquals(otherSource.hashCode(), checkpoint.hashCode())
        assertNotEquals(otherTime, checkpoint)
        assertNotEquals(otherTime.hashCode(), checkpoint.hashCode())
        assertNotEquals<Any>(checkpoint, "2024")
    }
}

class CiCheckpointTest {
    private val sourceId = SourceId("gitlab-ci")

    private val upTo = Instant.parse("2024-01-01T00:00:00Z")

    @Test
    fun `a ci checkpoint holds its source and the point in time it has read up to`() {
        val checkpoint = CiCheckpoint(sourceId, upTo)
        assertEquals(sourceId, checkpoint.sourceId)
        assertEquals(upTo, checkpoint.upTo)
    }

    @Test
    fun `the point in time is truncated to milliseconds`() {
        val checkpoint = CiCheckpoint(sourceId, Instant.parse("2024-01-01T00:00:00.123456Z"))
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), checkpoint.upTo)
    }

    @Test
    fun `a ci checkpoint shows its values`() {
        assertEquals(
            "CiCheckpoint(sourceId=SourceId(value=gitlab-ci), upTo=2024-01-01T00:00:00Z)",
            CiCheckpoint(sourceId, upTo).toString(),
        )
    }

    @Test
    fun `two ci checkpoints that differ only below the millisecond are equal with the same hash code`() {
        val one = CiCheckpoint(sourceId, Instant.parse("2024-01-01T00:00:00.123456Z"))
        val other = CiCheckpoint(sourceId, Instant.parse("2024-01-01T00:00:00.123999Z"))
        assertEquals(other, one)
        assertEquals(other.hashCode(), one.hashCode())
    }

    @Test
    fun `a ci checkpoint that differs in source or point in time is unequal with a different hash code`() {
        val checkpoint = CiCheckpoint(sourceId, upTo)
        val otherSource = CiCheckpoint(SourceId("github-ci"), upTo)
        val otherTime = CiCheckpoint(sourceId, Instant.parse("2024-06-01T00:00:00Z"))
        assertNotEquals(otherSource, checkpoint)
        assertNotEquals(otherSource.hashCode(), checkpoint.hashCode())
        assertNotEquals(otherTime, checkpoint)
        assertNotEquals(otherTime.hashCode(), checkpoint.hashCode())
        assertNotEquals<Any>(checkpoint, "2024")
    }
}

class RefHeadTest {
    private val ref = Branch.Key(SourceId("git-vcs"), "main")

    private val head = Commit.Key("abc123")

    @Test
    fun `a ref head holds its ref and the commit the ref points at`() {
        val refHead = RefHead(ref, head)
        assertEquals(ref, refHead.ref)
        assertEquals(head, refHead.head)
    }

    @Test
    fun `two ref heads of one ref and commit are equal with the same hash code`() {
        assertEquals(RefHead(ref, head), RefHead(ref, head))
        assertEquals(RefHead(ref, head).hashCode(), RefHead(ref, head).hashCode())
    }

    @Test
    fun `a ref head that differs in ref or head is unequal`() {
        val refHead = RefHead(ref, head)
        val otherRef = RefHead(Branch.Key(SourceId("git-vcs"), "dev"), head)
        val otherHead = RefHead(ref, Commit.Key("9f2e41"))
        assertNotEquals(otherRef, refHead)
        assertNotEquals(otherHead, refHead)
        assertNotEquals<Any>(refHead, "abc123")
    }
}
