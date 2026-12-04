package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.BatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CiCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId

/** Port `CiSource`: row `CiSource` of `docs/architecture/ports.md`. */
interface CiSource {
    fun read(
        source: Source,
        runId: IndexingRunId,
        checkpoint: CiCheckpoint?,
        window: IndexWindow,
    ): BatchSequence<ItemBatch>

    fun testConnection(source: Source): CallResult<Unit>
}
