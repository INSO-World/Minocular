package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FakeRunRegistry
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.concurrentList
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.RunLease
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.indexing.domain.aRunLease
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Proves the class `CancelIndexingRunUseCase`: `use-cases.md`, row "Cancel the active run", and ADR 0002, amendment "Blob content
 * and Cancellation". The use case records the Cancellation in `RunRegistry`; the Indexing Run learns of the Cancellation from the
 * answer to its next update of the run snapshot (`StartIndexingRunUseCaseCancellationTest`).
 */
class CancelIndexingRunUseCaseTest {
    // The Clock reads below the millisecond; `core` truncates every point in time to milliseconds (`core/README.md`, rule 6).
    private val clock = MutableClock(Instant.parse("2026-12-14T10:00:00.123456Z"))
    private val registry = FakeRunRegistry(concurrentList(), clock)
    private val useCase = CancelIndexingRunUseCase(registry, clock)

    @Test
    fun `a Cancellation of the active Indexing Run returns Cancelling`() {
        givenActiveRun(IndexingRunId("R7"))

        val result = useCase.cancel(IndexingRunId("R7"))

        assertEquals(CancelResult.Cancelling, result)
    }

    @Test
    fun `a Cancellation of the active Indexing Run is recorded at the time of the Clock truncated to milliseconds`() {
        givenActiveRun(IndexingRunId("R7"))

        useCase.cancel(IndexingRunId("R7"))

        assertEquals(Instant.parse("2026-12-14T10:00:00.123Z"), registry.cancellationRequestedAt)
    }

    @Test
    fun `a Cancellation without an active Indexing Run returns NotActive`() {
        val result = useCase.cancel(IndexingRunId("R7"))

        assertEquals(CancelResult.NotActive, result)
    }

    @Test
    fun `a Cancellation without an active Indexing Run records nothing`() {
        useCase.cancel(IndexingRunId("R7"))

        assertNull(registry.cancellationRequestedAt)
    }

    @Test
    fun `a Cancellation with the id of no active Indexing Run returns NotActive`() {
        givenActiveRun(IndexingRunId("R7"))

        val result = useCase.cancel(IndexingRunId("R8"))

        assertEquals(CancelResult.NotActive, result)
    }

    @Test
    fun `a Cancellation with the id of no active Indexing Run records nothing`() {
        givenActiveRun(IndexingRunId("R7"))

        useCase.cancel(IndexingRunId("R8"))

        assertNull(registry.cancellationRequestedAt)
    }

    @Test
    fun `a Cancellation at the end of the Run lease returns NotActive`() {
        // ADR 0002, amendment "Blob content and Cancellation": an Indexing Run whose Run lease has expired counts as dead.
        givenActiveRun(IndexingRunId("R7"), aRunLease(Instant.parse("2026-12-14T10:00:00.123Z"), Instant.parse("2026-12-14T10:02:00.123Z")))
        clock.advance(Duration.ofMinutes(2))

        val result = useCase.cancel(IndexingRunId("R7"))

        assertEquals(CancelResult.NotActive, result)
    }

    @Test
    fun `a Cancellation 1 ms before the end of the Run lease returns Cancelling`() {
        givenActiveRun(IndexingRunId("R7"), aRunLease(Instant.parse("2026-12-14T10:00:00.123Z"), Instant.parse("2026-12-14T10:02:00.123Z")))
        clock.advance(Duration.ofMinutes(2).minusMillis(1))

        val result = useCase.cancel(IndexingRunId("R7"))

        assertEquals(CancelResult.Cancelling, result)
    }

    /** Begins the Indexing Run with the Run lease, as the active Indexing Run of Project P. */
    private fun givenActiveRun(
        runId: IndexingRunId,
        lease: RunLease = aRunLease(Instant.parse("2026-12-14T10:00:00.123Z")),
    ) {
        registry.runId = runId
        registry.beginIndexingRun(ProjectId("P"), SelectedSourceKinds(setOf(SourceKind.VCS)), RunMode.FULL, null, null, lease)
    }
}
