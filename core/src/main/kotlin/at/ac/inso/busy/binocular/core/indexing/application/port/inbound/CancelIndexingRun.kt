package at.ac.inso.busy.binocular.core.indexing.application.port.inbound

import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId

/** Inbound port `CancelIndexingRun`: `docs/architecture/use-cases.md`, section "Inbound use cases". */
interface CancelIndexingRun {
    fun cancel(runId: IndexingRunId): CancelResult
}
