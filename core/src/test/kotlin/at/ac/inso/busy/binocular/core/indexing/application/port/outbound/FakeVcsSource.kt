package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.FakeBatches
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.vcs.domain.Ref
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * A VcsSource that answers the Refs of each Source and the batches of each Walk that a test gives it. Each call is written into the
 * shared list of calls, as "refs backend-git" or "walk backend-git main", so that a test can check the order of the calls across
 * the ports. The fake accepts calls from several threads in parallel.
 */
class FakeVcsSource(
    private val calls: MutableList<String>,
) : VcsSource {
    val refs = ConcurrentHashMap<SourceId, CallResult<List<RefHead>>>()
    val walks = ConcurrentHashMap<Ref.Key, FakeBatches<VcsBatch>>()

    /** The Index window of each Walk, in the order of the Walks. */
    val windows: MutableList<IndexWindow> = Collections.synchronizedList(mutableListOf())

    override fun refs(source: Source): CallResult<List<RefHead>> {
        calls += "refs ${source.id.value}"
        return refs.getValue(source.id)
    }

    override fun walk(
        source: Source,
        runId: IndexingRunId,
        head: RefHead,
        checkpoint: VcsCheckpoint?,
        window: IndexWindow,
    ): FakeBatches<VcsBatch> {
        calls += "walk ${source.id.value} ${head.ref.name}"
        windows += window
        return walks.getValue(head.ref)
    }

    override fun testConnection(source: Source): CallResult<Unit> = error("an Indexing Run does not call this operation while it reads")
}
