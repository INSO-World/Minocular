package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.RunLease
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * `CancelIndexingRunUseCase`: `use-cases.md`, row "Cancel the active run", and ADR 0002, amendment "Blob content and Cancellation".
 * The use case records the Cancellation in `RunRegistry`; the Indexing Run learns of the Cancellation from the answer to its next
 * update of the run snapshot (`StartIndexingRunUseCaseTest`).
 */
class CancelIndexingRunUseCaseTest {
    private val calls = concurrentList<String>()

    // The Clock reads below the millisecond; `core` truncates every point in time to milliseconds (`core/README.md`, rule 6).
    private val clock = MutableClock(Instant.parse("2026-12-14T10:00:00.123456Z"))
    private val now = Instant.parse("2026-12-14T10:00:00.123Z")

    private val registry = FakeRunRegistry(calls, clock)
    private val useCase = CancelIndexingRunUseCase(registry, clock)
    private val runId = IndexingRunId("R7")

    /** Begins Indexing Run R7 with a Run lease that ends 2 min after the time of the Clock. */
    private fun givenActiveRun() {
        registry.runId = runId
        val lease = RunLease(now, now.plus(Duration.ofMinutes(2)))
        registry.beginIndexingRun(ProjectId("P"), SelectedSourceKinds(setOf(SourceKind.VCS)), RunMode.FULL, null, null, lease)
    }

    @Test
    fun `a Cancellation of the active Indexing Run returns Cancelling and is recorded at the time of the Clock in milliseconds`() {
        givenActiveRun()

        assertEquals(CancelResult.Cancelling, useCase.cancel(runId))

        assertEquals(listOf(runId to now), registry.cancellations)
        assertTrue(registry.cancellationRecorded)
    }

    @Test
    fun `a Cancellation without an active Indexing Run returns NotActive and records nothing`() {
        assertEquals(CancelResult.NotActive, useCase.cancel(runId))

        assertFalse(registry.cancellationRecorded)
    }

    @Test
    fun `a Cancellation with the id of no active Indexing Run returns NotActive and records nothing`() {
        givenActiveRun()

        assertEquals(CancelResult.NotActive, useCase.cancel(IndexingRunId("R8")))

        assertFalse(registry.cancellationRecorded)
    }

    @Test
    fun `a Cancellation of an Indexing Run whose Run lease has expired at the time of the Clock returns NotActive`() {
        // ADR 0002, amendment "Blob content and Cancellation": an Indexing Run whose Run lease has expired counts as dead. The Run
        // lease ends at 10:02:00.123Z; 1 ms earlier the Cancellation is still recorded.
        givenActiveRun()
        clock.advance(Duration.ofMinutes(2))

        assertEquals(CancelResult.NotActive, useCase.cancel(runId))
        assertFalse(registry.cancellationRecorded)

        clock.advance(Duration.ofMillis(-1))
        assertEquals(CancelResult.Cancelling, useCase.cancel(runId))
    }
}
