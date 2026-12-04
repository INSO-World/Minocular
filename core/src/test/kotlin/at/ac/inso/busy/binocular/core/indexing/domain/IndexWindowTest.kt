package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class IndexWindowTest {
    private val start = Instant.parse("2024-01-01T00:00:00Z")

    private val end = Instant.parse("2025-01-01T00:00:00Z")

    @Test
    fun `the dates of one year give the range from the first day to the day after the last day`() {
        val range = IndexWindow.Range.fromDates(LocalDate.parse("2024-01-01"), LocalDate.parse("2024-12-31"))
        assertEquals(IndexWindow.Range(start, end), range)
    }

    @Test
    fun `dates without a last day give no end`() {
        val range = IndexWindow.Range.fromDates(LocalDate.parse("2024-01-01"), null)
        assertEquals(start, range.start)
        assertEquals(null, range.end)
    }

    @Test
    fun `one day as both dates covers 24 hours`() {
        val range = IndexWindow.Range.fromDates(LocalDate.parse("2024-03-05"), LocalDate.parse("2024-03-05"))
        assertEquals(24L, Duration.between(range.start, checkNotNull(range.end)).toHours())
    }

    @Test
    fun `a range holds its start and its end`() {
        val range = IndexWindow.Range(start, end)
        assertEquals(start, range.start)
        assertEquals(end, range.end)
    }

    @Test
    fun `a range with no end is accepted`() {
        assertEquals(null, IndexWindow.Range(start, null).end)
    }

    @Test
    fun `an index window shows its range or all history`() {
        assertEquals("Range(start=2024-01-01T00:00:00Z, end=2025-01-01T00:00:00Z)", IndexWindow.Range(start, end).toString())
        assertEquals("Range(start=2024-01-01T00:00:00Z, end=null)", IndexWindow.Range(start, null).toString())
        assertEquals("AllHistory", IndexWindow.AllHistory.toString())
    }

    @Test
    fun `both ends are truncated to milliseconds`() {
        val range = IndexWindow.Range(Instant.parse("2024-01-01T00:00:00.123456Z"), Instant.parse("2025-01-01T00:00:00.999999Z"))
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), range.start)
        assertEquals(Instant.parse("2025-01-01T00:00:00.999Z"), range.end)
    }

    @Test
    fun `a range that ends at its start is rejected`() {
        assertFailsWith<IllegalArgumentException> { IndexWindow.Range(start, start) }
    }

    @Test
    fun `a range that ends before its start is rejected`() {
        assertFailsWith<IllegalArgumentException> { IndexWindow.Range(end, start) }
    }

    @Test
    fun `a range whose ends differ only below the millisecond is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            IndexWindow.Range(Instant.parse("2024-01-01T00:00:00.123456Z"), Instant.parse("2024-01-01T00:00:00.123999Z"))
        }
    }

    @Test
    fun `two ranges with the same start and end are equal with the same hash code`() {
        assertEquals(IndexWindow.Range(start, end), IndexWindow.Range(start, end))
        assertEquals(IndexWindow.Range(start, null).hashCode(), IndexWindow.Range(start, null).hashCode())
    }

    @Test
    fun `a range that differs in start or end is unequal with a different hash code`() {
        val range = IndexWindow.Range(start, end)
        val otherStart = IndexWindow.Range(Instant.parse("2024-06-01T00:00:00Z"), end)
        val otherEnd = IndexWindow.Range(start, Instant.parse("2026-01-01T00:00:00Z"))
        assertNotEquals(otherStart, range)
        assertNotEquals(otherStart.hashCode(), range.hashCode())
        assertNotEquals(otherEnd, range)
        assertNotEquals(otherEnd.hashCode(), range.hashCode())
    }

    @Test
    fun `a range is unequal to all history`() {
        assertNotEquals<Any>(IndexWindow.Range(start, end), IndexWindow.AllHistory)
        assertNotEquals<Any>(IndexWindow.AllHistory, IndexWindow.Range(start, end))
    }

    @Test
    fun `a range is unequal to a string`() {
        assertNotEquals<Any>(IndexWindow.Range(start, end), "2024")
    }
}

class ResetCodeTest {
    @Test
    fun `a reset code holds its value`() {
        assertEquals("RESET-7", ResetCode("RESET-7").value)
    }

    @Test
    fun `two reset codes of one value are equal with the same hash code`() {
        assertEquals(ResetCode("RESET-7"), ResetCode("RESET-7"))
        assertEquals(ResetCode("RESET-7").hashCode(), ResetCode("RESET-7").hashCode())
    }

    @Test
    fun `two reset codes of other values are unequal`() {
        val code = ResetCode("RESET-7")
        assertNotEquals(ResetCode("RESET-8"), code)
        assertNotEquals<Any>(code, "RESET-7")
    }

    @Test
    fun `the reset code depends on the project, on both windows and on the latest run`() {
        val project = ProjectId("P")
        val year = IndexWindow.Range.fromDates(LocalDate.parse("2024-01-01"), null)
        val run = IndexingRunId("R7")
        val code = ResetCode.of(project, IndexWindow.AllHistory, year, run)
        assertEquals(code, ResetCode.of(project, IndexWindow.AllHistory, IndexWindow.Range(year.start, null), run))
        listOf(
            ResetCode.of(ProjectId("Q"), IndexWindow.AllHistory, year, run),
            ResetCode.of(project, year, IndexWindow.AllHistory, run),
            ResetCode.of(project, IndexWindow.AllHistory, IndexWindow.AllHistory, run),
            ResetCode.of(project, IndexWindow.AllHistory, year, IndexingRunId("R8")),
        ).forEach { assertNotEquals(it, code) }
    }

    @Test
    fun `a change of the derivation of the reset code fails the build`() {
        val run = IndexingRunId("R7")
        val open = IndexWindow.Range.fromDates(LocalDate.parse("2024-01-01"), null)
        val closed = IndexWindow.Range.fromDates(LocalDate.parse("2024-01-01"), LocalDate.parse("2024-12-31"))
        assertEquals("4867622cab77958a", ResetCode.of(ProjectId("P"), IndexWindow.AllHistory, open, run).value)
        assertEquals("de7b5d6c723b4f64", ResetCode.of(ProjectId("P"), IndexWindow.AllHistory, closed, run).value)
    }

    @Test
    fun `a blank reset code is rejected`() {
        assertFailsWith<IllegalArgumentException> { ResetCode("") }
        assertFailsWith<IllegalArgumentException> { ResetCode(" ") }
    }
}

class SourceDeletionTest {
    private val sourceId = SourceId("git-vcs")

    @Test
    fun `a source deletion holds its source, its kind, its source state and its three counts`() {
        val deletion = SourceDeletion(sourceId, SourceKind.VCS, SourceState.Incomplete, 3L, 2L, 1L)
        assertEquals(sourceId, deletion.sourceId)
        assertEquals(SourceKind.VCS, deletion.kind)
        assertEquals(SourceState.Incomplete, deletion.state)
        assertEquals(3L, deletion.facts)
        assertEquals(2L, deletion.checkpoints)
        assertEquals(1L, deletion.runRecords)
    }

    @Test
    fun `a source deletion of nothing to delete is accepted`() {
        val deletion = SourceDeletion(sourceId, SourceKind.CI, SourceState.NotIndexed, 0L, 0L, 0L)
        assertEquals(0L, deletion.facts)
        assertEquals(0L, deletion.checkpoints)
        assertEquals(0L, deletion.runRecords)
    }

    @Test
    fun `a negative number of facts is rejected`() {
        assertFailsWith<IllegalArgumentException> { SourceDeletion(sourceId, SourceKind.VCS, SourceState.Incomplete, -1L, 0L, 0L) }
    }

    @Test
    fun `a negative number of checkpoints is rejected`() {
        assertFailsWith<IllegalArgumentException> { SourceDeletion(sourceId, SourceKind.VCS, SourceState.Incomplete, 0L, -1L, 0L) }
    }

    @Test
    fun `a negative number of run records is rejected`() {
        assertFailsWith<IllegalArgumentException> { SourceDeletion(sourceId, SourceKind.VCS, SourceState.Incomplete, 0L, 0L, -1L) }
    }
}

class SourceStateTest {
    private val asOf = Instant.parse("2024-01-01T00:00:00Z")

    @Test
    fun `not indexed and incomplete are source states beside themselves`() {
        assertEquals<SourceState>(SourceState.NotIndexed, SourceState.NotIndexed)
        assertEquals(SourceState.Incomplete, SourceState.Incomplete)
        assertNotEquals<SourceState>(SourceState.NotIndexed, SourceState.Incomplete)
        assertNotEquals<Any>(SourceState.NotIndexed, "not indexed")
    }

    @Test
    fun `an indexed source state holds its as-of time`() {
        assertEquals(asOf, SourceState.Indexed(asOf).asOf)
    }

    @Test
    fun `the as-of time is truncated to milliseconds`() {
        assertEquals(Instant.parse("2024-01-01T00:00:00.123Z"), SourceState.Indexed(Instant.parse("2024-01-01T00:00:00.123456Z")).asOf)
    }

    @Test
    fun `an indexed source state shows its as-of time`() {
        assertEquals("Indexed(asOf=2024-01-01T00:00:00Z)", SourceState.Indexed(asOf).toString())
    }

    @Test
    fun `two indexed source states that differ only below the millisecond are equal with the same hash code`() {
        val one = SourceState.Indexed(Instant.parse("2024-01-01T00:00:00.123456Z"))
        val other = SourceState.Indexed(Instant.parse("2024-01-01T00:00:00.123999Z"))
        assertEquals(other, one)
        assertEquals(other.hashCode(), one.hashCode())
    }

    @Test
    fun `an indexed source state of another as-of time is unequal with a different hash code`() {
        val state = SourceState.Indexed(asOf)
        val other = SourceState.Indexed(Instant.parse("2024-06-01T00:00:00Z"))
        assertNotEquals(other, state)
        assertNotEquals(other.hashCode(), state.hashCode())
        assertNotEquals<Any>(state, "2024")
    }
}
