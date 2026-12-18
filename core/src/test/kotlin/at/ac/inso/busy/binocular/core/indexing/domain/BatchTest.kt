package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.recording.domain.ProviderStatementId
import at.ac.inso.busy.binocular.core.recording.domain.ReportedOrObserved
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import at.ac.inso.busy.binocular.core.recording.domain.Value
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/**
 * Proves the rules of `FactBatch`, among them invariant 7 of project.md, section "Invariants".
 */
class FactBatchTest {
    private val projectId = ProjectId("backend")

    private val sourceId = SourceId("gitlab-its")

    private val stub = CommitStub(Commit.Key("abc123"), listOf(Commit.Key("9f2e41")))

    private val blob = Blob(ProjectId("backend"), Blob.Key("9f2e41"), byteArrayOf(1, 2))

    private val checkpoint = VcsCheckpoint(Branch.Key(SourceId("git-vcs"), "main"), Commit.Key("abc123"))

    private fun aFact(
        project: String = "backend",
        id: String = "gitlab-its",
    ) = Fact(
        SourceRef(ProjectId(project), SourceId(id)),
        TestKey(EntityKind.ISSUE, "SHOP-1"),
        CanonicalAttribute("title"),
        Value.Text("Old bug"),
        Instant.parse("2024-01-01T00:00:00Z"),
        ReportedOrObserved.Reported(ProviderStatementId("10023")),
        IndexingRunId("R7"),
    )

    @Test
    fun `a batch holds its project, its facts, its commit stubs, its blobs and its checkpoint`() {
        val batch = FactBatch(projectId, listOf(aFact()), listOf(stub), listOf(blob), checkpoint)
        assertEquals(projectId, batch.projectId)
        assertEquals(listOf(aFact()), batch.facts)
        assertEquals(listOf(stub), batch.commitStubs)
        assertEquals(listOf(blob), batch.blobs)
        assertEquals(checkpoint, batch.checkpoint)
    }

    @Test
    fun `a batch of facts of sources of its project is accepted`() {
        val batch = FactBatch(projectId, listOf(aFact(id = "gitlab-its"), aFact(id = "gitlab-its-2")))
        assertEquals(2, batch.facts.size)
    }

    @Test
    fun `core rejects a batch with a Fact whose Source belongs to another Project than the batch`() {
        assertFailsWith<IllegalArgumentException> { FactBatch(projectId, listOf(aFact(), aFact(project = "frontend"))) }
    }

    @Test
    fun `commit stubs and blobs default to none and the checkpoint to null`() {
        val batch = FactBatch(projectId, listOf(aFact()))
        assertEquals(emptyList(), batch.commitStubs)
        assertEquals(emptyList(), batch.blobs)
        assertEquals(null, batch.checkpoint)
    }

    @Test
    fun `a batch with two blobs of one hash is rejected, with equal or with other content`() {
        val equal = Blob(ProjectId("backend"), Blob.Key("9f2e41"), byteArrayOf(1, 2))
        val other = Blob(ProjectId("backend"), Blob.Key("9f2e41"), byteArrayOf(3))
        listOf(equal, other).forEach {
            assertFailsWith<IllegalArgumentException> { FactBatch(projectId, emptyList(), blobs = listOf(blob, it)) }
        }
    }

    @Test
    fun `a batch with a blob of another project is rejected`() {
        val foreign = Blob(ProjectId("frontend"), Blob.Key("9f2e41"), byteArrayOf(1, 2))
        assertFailsWith<IllegalArgumentException> { FactBatch(projectId, emptyList(), blobs = listOf(foreign)) }
    }

    @Test
    fun `an empty batch is accepted`() {
        assertEquals(emptyList(), FactBatch(projectId, emptyList()).facts)
    }
}

class VcsBatchTest {
    private val fact =
        Fact(
            SourceRef(ProjectId("backend"), SourceId("git-vcs")),
            TestKey(EntityKind.COMMIT, "abc123"),
            CanonicalAttribute("message"),
            Value.Text("Fix the window"),
            Instant.parse("2024-01-01T00:00:00Z"),
            ReportedOrObserved.Observed(),
            IndexingRunId("R7"),
        )

    private val stub = CommitStub(Commit.Key("9f2e41"), listOf(Commit.Key("b71c03")))

    private val blob = Blob(ProjectId("backend"), Blob.Key("9f2e41"), byteArrayOf(1, 2))

    private val otherBlob = Blob(ProjectId("backend"), Blob.Key("b71c03"), byteArrayOf(1, 2))

    @Test
    fun `a vcs batch holds its facts, its commit stubs and its blobs`() {
        val batch = VcsBatch(listOf(fact), listOf(stub), listOf(blob))
        assertEquals(listOf(fact), batch.facts)
        assertEquals(listOf(stub), batch.commitStubs)
        assertEquals(listOf(blob), batch.blobs)
    }

    @Test
    fun `a vcs batch of nothing is accepted`() {
        val batch = VcsBatch(emptyList(), emptyList(), emptyList())
        assertEquals(emptyList(), batch.facts)
        assertEquals(emptyList(), batch.commitStubs)
        assertEquals(emptyList(), batch.blobs)
    }

    @Test
    fun `a vcs batch with two blobs of one key is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            VcsBatch(
                emptyList(),
                emptyList(),
                listOf(blob, Blob(ProjectId("backend"), Blob.Key("9f2e41"), byteArrayOf(3)))
            )
        }
        assertFailsWith<IllegalArgumentException> {
            VcsBatch(
                emptyList(),
                emptyList(),
                listOf(blob, Blob(ProjectId("backend"), Blob.Key("9f2e41"), byteArrayOf(1, 2)))
            )
        }
    }

    @Test
    fun `a vcs batch with blobs of two keys is accepted`() {
        val batch = VcsBatch(emptyList(), emptyList(), listOf(blob, otherBlob))
        assertEquals(listOf(blob, otherBlob), batch.blobs)
    }

    @Test
    fun `two vcs batches of the same facts, commit stubs and blobs are equal with the same hash code`() {
        assertEquals(VcsBatch(listOf(fact), listOf(stub), listOf(blob)), VcsBatch(listOf(fact), listOf(stub), listOf(blob)))
        assertEquals(
            VcsBatch(listOf(fact), listOf(stub), listOf(blob)).hashCode(),
            VcsBatch(listOf(fact), listOf(stub), listOf(blob)).hashCode(),
        )
    }

    @Test
    fun `a vcs batch that differs in its facts, its commit stubs or its blobs is unequal`() {
        val batch = VcsBatch(listOf(fact), listOf(stub), listOf(blob))
        assertNotEquals(VcsBatch(emptyList(), listOf(stub), listOf(blob)), batch)
        assertNotEquals(VcsBatch(listOf(fact), emptyList(), listOf(blob)), batch)
        assertNotEquals(VcsBatch(listOf(fact), listOf(stub), emptyList()), batch)
        assertNotEquals(VcsBatch(listOf(fact), listOf(stub), listOf(otherBlob)), batch)
        assertNotEquals<Any>(batch, "abc123")
    }
}

class ItemBatchTest {
    private val reachedUpTo = Instant.parse("2024-01-01T00:00:00Z")

    private val fact =
        Fact(
            SourceRef(ProjectId("backend"), SourceId("gitlab-its")),
            TestKey(EntityKind.ISSUE, "SHOP-1"),
            CanonicalAttribute("title"),
            Value.Text("Old bug"),
            reachedUpTo,
            ReportedOrObserved.Reported(ProviderStatementId("10023")),
            IndexingRunId("R7"),
        )

    private fun batch(
        facts: List<Fact> = listOf(fact),
        reachedUpTo: Instant = this.reachedUpTo,
        providerTotal: Long? = 50,
    ) = ItemBatch(facts, reachedUpTo, providerTotal)

    @Test
    fun `an item batch holds its facts, the point in time it reached and the provider total`() {
        val read = batch()
        assertEquals(listOf(fact), read.facts)
        assertEquals(reachedUpTo, read.reachedUpTo)
        assertEquals(50L, read.providerTotal)
    }

    @Test
    fun `an item batch of a provider that reports no total is accepted`() {
        assertNull(batch(providerTotal = null).providerTotal)
        assertEquals(emptyList(), batch(facts = emptyList()).facts)
    }

    @Test
    fun `a provider total of no item is accepted and a negative one is rejected`() {
        assertEquals(0L, batch(providerTotal = 0).providerTotal)
        assertFailsWith<IllegalArgumentException> { batch(providerTotal = -1) }
    }

    @Test
    fun `the point in time is truncated to milliseconds`() {
        val read = batch(reachedUpTo = Instant.parse("2024-01-01T00:00:00.123456Z"))
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), read.reachedUpTo)
    }

    @Test
    fun `an item batch shows its values`() {
        assertEquals(
            "ItemBatch(facts=[], reachedUpTo=2024-01-01T00:00:00Z, providerTotal=50)",
            batch(facts = emptyList()).toString(),
        )
    }

    @Test
    fun `two item batches that differ only below the millisecond are equal with the same hash code`() {
        val one = batch(reachedUpTo = Instant.parse("2024-01-01T00:00:00.123456Z"))
        val other = batch(reachedUpTo = Instant.parse("2024-01-01T00:00:00.123999Z"))
        assertEquals(other, one)
        assertEquals(other.hashCode(), one.hashCode())
    }

    @Test
    fun `an item batch that differs in one property is unequal with a different hash code`() {
        val base = batch()
        val differsInOneProperty =
            listOf(
                batch(facts = emptyList()),
                batch(reachedUpTo = Instant.parse("2024-06-01T00:00:00Z")),
                batch(providerTotal = 51),
                batch(providerTotal = null),
            )
        differsInOneProperty.forEach { other ->
            assertNotEquals(other, base)
            assertNotEquals(other.hashCode(), base.hashCode())
        }
        assertNotEquals<Any>(base, "2024")
    }
}

class LatestFactKeyTest {
    private val sourceId = SourceId("gitlab-its")

    private val entity = TestKey(EntityKind.ISSUE, "SHOP-1")

    private val attribute = CanonicalAttribute("title")

    @Test
    fun `a latest fact key holds its source, its entity and its attribute`() {
        val key = LatestFactKey(sourceId, entity, attribute)
        assertEquals(sourceId, key.sourceId)
        assertEquals(entity, key.entity)
        assertEquals(attribute, key.attribute)
    }

    @Test
    fun `two latest fact keys of the same source, entity and attribute are equal with the same hash code`() {
        assertEquals(LatestFactKey(sourceId, entity, attribute), LatestFactKey(sourceId, entity, attribute))
        assertEquals(LatestFactKey(sourceId, entity, attribute).hashCode(), LatestFactKey(sourceId, entity, attribute).hashCode())
    }

    @Test
    fun `a latest fact key that differs in one property is unequal`() {
        val key = LatestFactKey(sourceId, entity, attribute)
        val differsInOneProperty =
            listOf(
                LatestFactKey(SourceId("github-its"), entity, attribute),
                LatestFactKey(sourceId, TestKey(EntityKind.ISSUE, "SHOP-2"), attribute),
                LatestFactKey(sourceId, entity, CanonicalAttribute("state")),
            )
        differsInOneProperty.forEach { other ->
            assertNotEquals(other, key)
        }
        assertNotEquals<Any>(key, "SHOP-1")
    }
}
