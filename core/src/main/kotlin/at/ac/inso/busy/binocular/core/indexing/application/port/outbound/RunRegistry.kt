package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.CancelResult
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildId
import at.ac.inso.busy.binocular.core.indexing.domain.RebuildStart
import at.ac.inso.busy.binocular.core.indexing.domain.ResetCode
import at.ac.inso.busy.binocular.core.indexing.domain.RunControl
import at.ac.inso.busy.binocular.core.indexing.domain.RunLease
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.RunSummary
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Instant

/** Port `RunRegistry`: row `RunRegistry` of `docs/architecture/ports.md`. */
interface RunRegistry {
    fun beginIndexingRun(
        projectId: ProjectId,
        kinds: SelectedSourceKinds,
        mode: RunMode,
        window: IndexWindow?,
        resetCode: ResetCode?,
        lease: RunLease,
    ): RunStart

    fun beginRebuild(
        projectId: ProjectId,
        lease: RunLease,
    ): RebuildStart

    /** Updates the run snapshot and renews the Run lease; updates and renews nothing when the answer is LEASE_LOST. */
    fun updateSnapshot(
        snapshot: RunSnapshot,
        lease: RunLease,
    ): RunControl

    /**
     * Records a Cancellation of an active Indexing Run. Returns NotActive, and records nothing, when no Indexing Run
     * with the id is active or its Run lease has expired at requestedAt.
     */
    fun requestCancellation(
        runId: IndexingRunId,
        requestedAt: Instant,
    ): CancelResult

    /** Throws, and records nothing, when the Indexing Run is not active any more. */
    fun finishIndexingRun(summary: RunSummary)

    /** Throws, and records nothing, when the Rebuild on its own is not active any more. */
    fun finishRebuild(
        rebuildId: RebuildId,
        end: RebuildEnd,
    )
}
