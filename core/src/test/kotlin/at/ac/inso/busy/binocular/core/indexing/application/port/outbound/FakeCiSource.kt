package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CiCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * A CiSource that answers the batches of each Source that a test gives it. Each read is written into the shared list of calls, as
 * "read pipelines", so that a test can check the order of the calls across the ports. The fake accepts calls from several threads
 * in parallel.
 */
class FakeCiSource(
    private val calls: MutableList<String>,
) : CiSource {
    val sequences = ConcurrentHashMap<SourceId, FakeBatches<ItemBatch>>()

    /** The Index window of each read, in the order of the reads. */
    val windows: MutableList<IndexWindow> = Collections.synchronizedList(mutableListOf())

    override fun read(
        source: Source,
        runId: IndexingRunId,
        checkpoint: CiCheckpoint?,
        window: IndexWindow,
    ): FakeBatches<ItemBatch> {
        calls += "read ${source.id.value}"
        windows += window
        return sequences.getValue(source.id)
    }

    override fun testConnection(source: Source): CallResult<Unit> = error("an Indexing Run does not call this operation while it reads")
}
