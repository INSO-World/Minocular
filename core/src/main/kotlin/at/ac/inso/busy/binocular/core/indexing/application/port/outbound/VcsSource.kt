package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.BatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId

/** Port `VcsSource`: row `VcsSource` of `docs/architecture/ports.md`. */
interface VcsSource {
    fun refs(source: Source): CallResult<List<RefHead>>

    fun walk(
        source: Source,
        runId: IndexingRunId,
        head: RefHead,
        checkpoint: VcsCheckpoint?,
        window: IndexWindow,
    ): BatchSequence<VcsBatch>

    fun testConnection(source: Source): CallResult<Unit>
}
