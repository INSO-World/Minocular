package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.inbound.CancelIndexingRun
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.RunRegistry
import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Clock
import java.time.temporal.ChronoUnit

/**
 * Records a Cancellation of an active Indexing Run in `RunRegistry` (`use-cases.md`, row "Cancel the active run"; ADR 0002, amendment
 * "Blob content and Cancellation"). `RunRegistry` answers `NotActive` when no Indexing Run with the id is active or the Run lease of
 * the Indexing Run has expired at the time of the [Clock]. The Indexing Run learns of the Cancellation from the answer to its next
 * update of the run snapshot, also in another process, and stops as `indexing.md`, section "Cancellation", states.
 */
class CancelIndexingRunUseCase(
    private val registry: RunRegistry,
    private val clock: Clock,
) : CancelIndexingRun {
    override fun cancel(runId: IndexingRunId): CancelResult =
        registry.requestCancellation(runId, clock.instant().truncatedTo(ChronoUnit.MILLIS))
}
