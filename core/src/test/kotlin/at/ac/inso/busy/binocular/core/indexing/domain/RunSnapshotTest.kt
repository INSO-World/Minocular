package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class RunSnapshotTest {
    private val work: ActiveWork = ActiveWork.Run(IndexingRunId("R7"))

    private val projectId = ProjectId("backend")

    private val rebuild = RebuildProgress(RebuildState.WAITING, 0, null)

    private fun kind(
        kind: SourceKind,
        state: KindState = KindState.READING,
    ) = SourceKindProgress(kind, state, 1, null, null)

    @Test
    fun `a run snapshot holds its work, project, kinds, rebuild and warnings`() {
        val kinds = listOf(kind(SourceKind.VCS), kind(SourceKind.ITS))
        val snapshot = RunSnapshot(work, projectId, kinds, rebuild, listOf("gitlab answered slowly"))
        assertEquals(work, snapshot.work)
        assertEquals(projectId, snapshot.projectId)
        assertEquals(kinds, snapshot.kinds)
        assertEquals(rebuild, snapshot.rebuild)
        assertEquals(listOf("gitlab answered slowly"), snapshot.warnings)
    }

    @Test
    fun `an indexing run reads at least one source kind`() {
        assertFailsWith<IllegalArgumentException> { RunSnapshot(work, projectId, emptyList(), rebuild, emptyList()) }
    }

    @Test
    fun `a rebuild on its own reads no source kind`() {
        val rebuildOnItsOwn = ActiveWork.Rebuild(RebuildId("B1"))
        assertEquals(emptyList(), RunSnapshot(rebuildOnItsOwn, projectId, emptyList(), rebuild, emptyList()).kinds)
        assertFailsWith<IllegalArgumentException> {
            RunSnapshot(rebuildOnItsOwn, projectId, listOf(kind(SourceKind.VCS)), rebuild, emptyList())
        }
    }

    @Test
    fun `a run snapshot that names one source kind twice is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            RunSnapshot(work, projectId, listOf(kind(SourceKind.ITS), kind(SourceKind.ITS)), rebuild, emptyList())
        }
    }

    @Test
    fun `a run snapshot that differs in one property is unequal`() {
        val kinds = listOf(kind(SourceKind.VCS))
        val snapshot = RunSnapshot(work, projectId, kinds, rebuild, emptyList())
        val differsInOneProperty =
            listOf(
                RunSnapshot(ActiveWork.Run(IndexingRunId("R8")), projectId, kinds, rebuild, emptyList()),
                RunSnapshot(work, ProjectId("frontend"), kinds, rebuild, emptyList()),
                RunSnapshot(work, projectId, listOf(kind(SourceKind.CI)), rebuild, emptyList()),
                RunSnapshot(work, projectId, kinds, RebuildProgress(RebuildState.DONE, 3, 3), emptyList()),
                RunSnapshot(work, projectId, kinds, rebuild, listOf("a warning")),
            )
        differsInOneProperty.forEach { other ->
            assertNotEquals(other, snapshot)
        }
        assertEquals(RunSnapshot(work, projectId, kinds, rebuild, emptyList()), snapshot)
        assertEquals(RunSnapshot(work, projectId, kinds, rebuild, emptyList()).hashCode(), snapshot.hashCode())
        assertNotEquals<Any>(snapshot, "R7")
    }

    @Test
    fun `a done source kind of the snapshot carries its as-of time`() {
        val done = SourceKindProgress(SourceKind.VCS, KindState.DONE, 10, null, Instant.parse("2024-01-01T00:00:00Z"))
        assertEquals(
            Instant.parse("2024-01-01T00:00:00Z"),
            RunSnapshot(work, projectId, listOf(done), rebuild, emptyList()).kinds.single().asOf
        )
    }
}

class SourceKindProgressTest {
    private val asOf = Instant.parse("2024-01-01T00:00:00Z")

    private fun progress(
        kind: SourceKind = SourceKind.ITS,
        state: KindState = KindState.DONE,
        itemsRead: Long = 40,
        providerTotal: Long? = 50,
        asOf: Instant? = this.asOf,
    ) = SourceKindProgress(kind, state, itemsRead, providerTotal, asOf)

    @Test
    fun `a source kind progress holds all its properties`() {
        val read = progress()
        assertEquals(SourceKind.ITS, read.kind)
        assertEquals(KindState.DONE, read.state)
        assertEquals(40L, read.itemsRead)
        assertEquals(50L, read.providerTotal)
        assertEquals(asOf, read.asOf)
    }

    @Test
    fun `a source kind that is not done has no as-of time and no provider total`() {
        val read = progress(state = KindState.READING, providerTotal = null, asOf = null)
        assertEquals(KindState.READING, read.state)
        assertNull(read.providerTotal)
        assertNull(read.asOf)
    }

    @Test
    fun `no items read is accepted and a negative number of items is rejected`() {
        assertEquals(0L, progress(itemsRead = 0).itemsRead)
        assertFailsWith<IllegalArgumentException> { progress(itemsRead = -1) }
    }

    @Test
    fun `a provider total of no is accepted and a negative one is rejected`() {
        assertEquals(0L, progress(providerTotal = 0).providerTotal)
        assertFailsWith<IllegalArgumentException> { progress(providerTotal = -1) }
    }

    @Test
    fun `only a done source kind has an as-of time`() {
        assertFailsWith<IllegalArgumentException> { progress(asOf = null) }
        assertFailsWith<IllegalArgumentException> { progress(state = KindState.READING) }
        assertFailsWith<IllegalArgumentException> { progress(state = KindState.WAITING) }
    }

    @Test
    fun `the as-of time is truncated to milliseconds`() {
        val read = progress(asOf = Instant.parse("2024-01-01T00:00:00.123456Z"))
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), read.asOf)
    }

    @Test
    fun `a source kind progress shows its values`() {
        assertEquals(
            "SourceKindProgress(kind=ITS, state=DONE, itemsRead=40, providerTotal=50, asOf=2024-01-01T00:00:00Z)",
            progress().toString(),
        )
    }

    @Test
    fun `two progresses that differ only below the millisecond are equal with the same hash code`() {
        val one = progress(asOf = Instant.parse("2024-01-01T00:00:00.123456Z"))
        val other = progress(asOf = Instant.parse("2024-01-01T00:00:00.123999Z"))
        assertEquals(other, one)
        assertEquals(other.hashCode(), one.hashCode())
    }

    @Test
    fun `a progress that differs in one property is unequal with a different hash code`() {
        val base = progress()
        val differsInOneProperty =
            listOf(
                progress(kind = SourceKind.CI),
                progress(state = KindState.READING, asOf = null),
                progress(itemsRead = 41),
                progress(providerTotal = 51),
                progress(providerTotal = null),
                progress(asOf = Instant.parse("2024-06-01T00:00:00Z")),
            )
        differsInOneProperty.forEach { other ->
            assertNotEquals(other, base)
            assertNotEquals(other.hashCode(), base.hashCode())
        }
        assertNotEquals<Any>(base, "ITS")
    }
}
