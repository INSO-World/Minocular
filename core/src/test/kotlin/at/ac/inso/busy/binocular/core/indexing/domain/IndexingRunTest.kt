package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class RunLeaseTest {
    private val renewedAt = Instant.parse("2024-01-01T00:00:00Z")

    private val until = Instant.parse("2024-01-01T00:02:00Z")

    @Test
    fun `a run lease holds its renewal and its end`() {
        val lease = RunLease(renewedAt, until)
        assertEquals(renewedAt, lease.renewedAt)
        assertEquals(until, lease.until)
    }

    @Test
    fun `both points in time are truncated to milliseconds`() {
        val lease = RunLease(Instant.parse("2024-01-01T00:00:00.123456Z"), Instant.parse("2024-01-01T00:02:00.999999Z"))
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), lease.renewedAt)
        assertEquals(Instant.parse("2024-01-01T00:02:00.999Z"), lease.until)
    }

    @Test
    fun `a lease that ends at its renewal is rejected`() {
        assertFailsWith<IllegalArgumentException> { RunLease(renewedAt, renewedAt) }
    }

    @Test
    fun `a lease that ends before its renewal is rejected`() {
        assertFailsWith<IllegalArgumentException> { RunLease(until, renewedAt) }
    }

    @Test
    fun `a lease whose ends differ only below the millisecond is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            RunLease(Instant.parse("2024-01-01T00:00:00.123456Z"), Instant.parse("2024-01-01T00:00:00.123999Z"))
        }
    }

    @Test
    fun `a run lease shows its renewal and its end`() {
        assertEquals("RunLease(renewedAt=2024-01-01T00:00:00Z, until=2024-01-01T00:02:00Z)", RunLease(renewedAt, until).toString())
    }

    @Test
    fun `two leases that differ only below the millisecond are equal with the same hash code`() {
        val one = RunLease(Instant.parse("2024-01-01T00:00:00.123456Z"), until)
        val other = RunLease(Instant.parse("2024-01-01T00:00:00.123999Z"), until)
        assertEquals(other, one)
        assertEquals(other.hashCode(), one.hashCode())
    }

    @Test
    fun `a lease that differs in renewal or end is unequal with a different hash code`() {
        val lease = RunLease(renewedAt, until)
        val otherRenewal = RunLease(Instant.parse("2024-01-01T00:01:00Z"), until)
        val otherEnd = RunLease(renewedAt, Instant.parse("2024-01-01T00:03:00Z"))
        assertNotEquals(otherRenewal, lease)
        assertNotEquals(otherRenewal.hashCode(), lease.hashCode())
        assertNotEquals(otherEnd, lease)
        assertNotEquals(otherEnd.hashCode(), lease.hashCode())
        assertNotEquals<Any>(lease, "2024")
    }
}

class ActiveWorkTest {
    private val runId = IndexingRunId("R7")

    private val rebuildId = RebuildId("B1")

    @Test
    fun `active work holds the id of its run or of its rebuild`() {
        assertEquals(runId, ActiveWork.Run(runId).runId)
        assertEquals(rebuildId, ActiveWork.Rebuild(rebuildId).rebuildId)
    }

    @Test
    fun `two active works of one id are equal with the same hash code`() {
        assertEquals(ActiveWork.Run(runId), ActiveWork.Run(runId))
        assertEquals(ActiveWork.Run(runId).hashCode(), ActiveWork.Run(runId).hashCode())
        assertEquals(ActiveWork.Rebuild(rebuildId), ActiveWork.Rebuild(rebuildId))
        assertEquals(ActiveWork.Rebuild(rebuildId).hashCode(), ActiveWork.Rebuild(rebuildId).hashCode())
    }

    @Test
    fun `a run and a rebuild are unequal, and so are two active works of other ids`() {
        val run = ActiveWork.Run(runId)
        assertNotEquals<ActiveWork>(ActiveWork.Rebuild(rebuildId), run)
        assertNotEquals(ActiveWork.Run(IndexingRunId("R8")), run)
        assertNotEquals(ActiveWork.Rebuild(RebuildId("B2")), ActiveWork.Rebuild(rebuildId))
        assertNotEquals<Any>(run, "R7")
    }
}

class RunStartTest {
    private val deletion = SourceDeletion(SourceId("git-vcs"), SourceKind.VCS, SourceState.Incomplete, 3L, 2L, 1L)

    private fun mismatch(deletions: List<SourceDeletion>) =
        RunStart.WindowMismatch(
            IndexWindow.AllHistory,
            IndexWindow.Range.fromDates(LocalDate.parse("2024-01-01"), null),
            deletions,
            setOf(SourceKind.VCS),
            ResetCode("RESET-7"),
        )

    @Test
    fun `a source appears once in a window mismatch`() {
        val other = deletion.copy(sourceId = SourceId("fork-vcs"))
        assertEquals(listOf(deletion, other), mismatch(listOf(deletion, other)).deletions)
        assertFailsWith<IllegalArgumentException> { mismatch(listOf(deletion, deletion)) }
    }
}

class SelectedSourceKindsTest {
    @Test
    fun `an indexing run selects at least one source kind`() {
        assertEquals(setOf(SourceKind.VCS), SelectedSourceKinds(setOf(SourceKind.VCS)).kinds)
        assertFailsWith<IllegalArgumentException> { SelectedSourceKinds(emptySet()) }
    }
}
