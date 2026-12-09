package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunSummaryTest {
    private val runId = IndexingRunId("R7")

    private val source =
        SourceSummary(SourceId("gitlab-its"), null, 0, emptyMap(), SourceOutcome.WINDOW_CLOSED, listOf("the window is closed"))

    private fun summary(
        end: RunEnd = RunEnd.COMPLETED,
        sources: List<SourceSummary> = listOf(source),
        kindsNotRead: Set<SourceKind> = setOf(SourceKind.CI),
        failureReason: String? = null,
    ) = RunSummary(runId, end, sources, kindsNotRead, failureReason)

    @Test
    fun `a run summary holds its run, its end, its sources and its kinds not read`() {
        val summary = summary()
        assertEquals(runId, summary.runId)
        assertEquals(RunEnd.COMPLETED, summary.end)
        assertEquals(listOf(source), summary.sources)
        assertEquals(setOf(SourceKind.CI), summary.kindsNotRead)
        assertNull(summary.failureReason)
    }

    @Test
    fun `a run summary of no source and no kind not read is accepted`() {
        val summary = summary(RunEnd.CANCELLED, emptyList(), emptySet())
        assertEquals(emptyList(), summary.sources)
        assertEquals(emptySet(), summary.kindsNotRead)
    }

    @Test
    fun `a source appears once in a run summary`() {
        assertFailsWith<IllegalArgumentException> { summary(sources = listOf(source, source)) }
        assertEquals(2, summary(sources = listOf(source, source.copy(sourceId = SourceId("github-its")))).sources.size)
    }

    @Test
    fun `a run summary never ends as interrupted`() {
        assertFailsWith<IllegalArgumentException> { summary(RunEnd.INTERRUPTED) }
    }

    @Test
    fun `only a completed run has completed its rebuild`() {
        assertTrue(summary(RunEnd.COMPLETED).rebuildCompleted)
        assertFalse(summary(RunEnd.CANCELLED).rebuildCompleted)
        assertFalse(summary(RunEnd.FAILED, failureReason = "the disk is full").rebuildCompleted)
    }

    @Test
    fun `a failed run, and only a failed run, states its reason`() {
        assertEquals("the disk is full", summary(RunEnd.FAILED, failureReason = "the disk is full").failureReason)
        assertFailsWith<IllegalArgumentException> { summary(RunEnd.FAILED) }
        assertFailsWith<IllegalArgumentException> { summary(RunEnd.FAILED, failureReason = " ") }
        assertFailsWith<IllegalArgumentException> { summary(RunEnd.COMPLETED, failureReason = "the disk is full") }
        assertFailsWith<IllegalArgumentException> { summary(RunEnd.CANCELLED, failureReason = "the disk is full") }
    }
}

class SourceSummaryTest {
    private val sourceId = SourceId("gitlab-its")

    private val range = IndexWindow.Range(Instant.parse("2024-01-01T00:00:00Z"), null)

    private val facts = mapOf(EntityKind.ISSUE to 3L)

    private fun summary(
        itemsExamined: Long = 10,
        outcome: SourceOutcome = SourceOutcome.CHANGES,
        warnings: List<String> = emptyList(),
        facts: Map<EntityKind, Long> = this.facts,
    ) = SourceSummary(sourceId, range, itemsExamined, facts, outcome, warnings)

    @Test
    fun `a source summary holds all its properties`() {
        val summary = summary(outcome = SourceOutcome.CHANGES, warnings = listOf("a warning"))
        assertEquals(sourceId, summary.sourceId)
        assertEquals(range, summary.rangeExamined)
        assertEquals(10L, summary.itemsExamined)
        assertEquals(facts, summary.factsByKind)
        assertEquals(SourceOutcome.CHANGES, summary.outcome)
        assertEquals(listOf("a warning"), summary.warnings)
    }

    @Test
    fun `a negative number of examined items is rejected`() {
        assertFailsWith<IllegalArgumentException> { summary(itemsExamined = -1) }
    }

    @Test
    fun `no examined item needs a warning`() {
        assertEquals(0L, summary(itemsExamined = 0, warnings = listOf("the token expired")).itemsExamined)
        assertFailsWith<IllegalArgumentException> { summary(itemsExamined = 0) }
    }

    @Test
    fun `no changes needs examined items and has no fact`() {
        assertEquals(
            SourceOutcome.NO_CHANGES,
            summary(itemsExamined = 1, outcome = SourceOutcome.NO_CHANGES, facts = emptyMap()).outcome,
        )
        assertEquals(
            SourceOutcome.NO_CHANGES,
            summary(itemsExamined = 1, outcome = SourceOutcome.NO_CHANGES, facts = mapOf(EntityKind.ISSUE to 0L)).outcome,
        )
        assertFailsWith<IllegalArgumentException> { summary(itemsExamined = 1, outcome = SourceOutcome.NO_CHANGES) }
        assertFailsWith<IllegalArgumentException> {
            summary(itemsExamined = 0, outcome = SourceOutcome.NO_CHANGES, facts = emptyMap(), warnings = listOf("the token expired"))
        }
    }

    @Test
    fun `changes needs at least one fact`() {
        assertFailsWith<IllegalArgumentException> { summary(facts = emptyMap()) }
        assertFailsWith<IllegalArgumentException> { summary(facts = mapOf(EntityKind.ISSUE to 0L)) }
    }

    @Test
    fun `a negative number of facts is rejected`() {
        assertFailsWith<IllegalArgumentException> { summary(facts = mapOf(EntityKind.ISSUE to -1L, EntityKind.NOTE to 2L)) }
    }

    @Test
    fun `nothing examined needs no examined item and a warning`() {
        val outcome = SourceOutcome.NOTHING_EXAMINED
        val warnings = listOf("the token expired")
        assertEquals(outcome, summary(itemsExamined = 0, outcome = outcome, warnings = warnings).outcome)
        assertFailsWith<IllegalArgumentException> { summary(itemsExamined = 0, outcome = outcome) }
        assertFailsWith<IllegalArgumentException> { summary(itemsExamined = 1, outcome = outcome, warnings = warnings) }
    }

    @Test
    fun `a closed window needs no warning and has neither examined items nor facts`() {
        fun closed(
            itemsExamined: Long,
            facts: Map<EntityKind, Long>,
        ) = SourceSummary(sourceId, range, itemsExamined, facts, SourceOutcome.WINDOW_CLOSED, emptyList())

        assertEquals(SourceOutcome.WINDOW_CLOSED, closed(0, emptyMap()).outcome)
        assertFailsWith<IllegalArgumentException> { closed(1, emptyMap()) }
        assertFailsWith<IllegalArgumentException> { closed(0, facts) }
    }

    @Test
    fun `two source summaries of the same properties are equal with the same hash code`() {
        assertEquals(summary(), summary())
        assertEquals(summary().hashCode(), summary().hashCode())
    }

    @Test
    fun `a source summary that differs in one property is unequal`() {
        val summary = summary()
        val differsInOneProperty =
            listOf(
                SourceSummary(SourceId("github-its"), range, 10, facts, SourceOutcome.CHANGES, emptyList()),
                SourceSummary(sourceId, IndexWindow.AllHistory, 10, facts, SourceOutcome.CHANGES, emptyList()),
                summary(itemsExamined = 11),
                SourceSummary(sourceId, range, 10, mapOf(EntityKind.ISSUE to 4L), SourceOutcome.CHANGES, emptyList()),
                summary(warnings = listOf("a warning")),
            )
        differsInOneProperty.forEach { other ->
            assertNotEquals(other, summary)
        }
        assertNotEquals<Any>(summary, "gitlab-its")
    }

    @Test
    fun `a Source read to its end with a Fact reports changes and no warning`() {
        val summary = SourceSummary.afterReading(sourceId, range, 10, facts)
        assertEquals(SourceSummary(sourceId, range, 10, facts, SourceOutcome.CHANGES, emptyList()), summary)
    }

    @Test
    fun `a Source read to its end with examined items and no Fact reports no changes and no warning`() {
        val summary = SourceSummary.afterReading(sourceId, range, 10, emptyMap())
        assertEquals(SourceSummary(sourceId, range, 10, emptyMap(), SourceOutcome.NO_CHANGES, emptyList()), summary)
    }

    @Test
    fun `a Source read to its end with no examined item reports nothing examined with a warning that names the Source`() {
        val summary = SourceSummary.afterReading(sourceId, range, 0, emptyMap())
        assertEquals(SourceOutcome.NOTHING_EXAMINED, summary.outcome)
        assertEquals(listOf("Source gitlab-its: the Indexing Run examined no item"), summary.warnings)
    }

    @Test
    fun `a Source with Facts and no examined item reports nothing examined with a warning`() {
        val summary = SourceSummary.afterReading(sourceId, range, 0, facts)
        assertEquals(SourceOutcome.NOTHING_EXAMINED, summary.outcome)
        assertEquals(facts, summary.factsByKind)
        assertEquals(1, summary.warnings.size)
    }
}
