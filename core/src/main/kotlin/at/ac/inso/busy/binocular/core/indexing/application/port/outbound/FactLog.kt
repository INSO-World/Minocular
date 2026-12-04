package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.ActiveWork
import at.ac.inso.busy.binocular.core.indexing.domain.Checkpoint
import at.ac.inso.busy.binocular.core.indexing.domain.FactBatch
import at.ac.inso.busy.binocular.core.indexing.domain.LatestFactKey
import at.ac.inso.busy.binocular.core.indexing.domain.ProjectionChunk
import at.ac.inso.busy.binocular.core.links.domain.Link
import at.ac.inso.busy.binocular.core.links.domain.LinkTarget
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.recording.domain.KeyPage
import at.ac.inso.busy.binocular.core.recording.domain.ListCursor
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub

/** Port `FactLog`: row `FactLog` of `docs/architecture/ports.md`. */
interface FactLog {
    /**
     * Appends the Facts, the Commit stubs, the Blobs and the Checkpoint of one batch in one transaction. Throws, and
     * appends nothing, when the Indexing Run is not the active Indexing Run of the Project any more.
     */
    fun append(
        batch: FactBatch,
        runId: IndexingRunId,
    )

    /** The Blobs of one Project by key; a key that the Project does not hold has no entry. */
    fun blobs(
        projectId: ProjectId,
        keys: Set<Blob.Key>,
    ): Map<Blob.Key, Blob>

    fun checkpoints(
        projectId: ProjectId,
        sourceId: SourceId,
    ): List<Checkpoint>

    fun latestFacts(
        projectId: ProjectId,
        keys: Set<LatestFactKey>,
    ): Map<LatestFactKey, Fact>

    /** The Commit stubs by Commit; a Commit without a Commit stub has no entry. */
    fun commitStubs(
        projectId: ProjectId,
        commits: Set<Commit.Key>,
    ): Map<Commit.Key, CommitStub>

    /** The unresolved Links by target. */
    fun unresolvedLinks(
        projectId: ProjectId,
        targets: Set<LinkTarget>,
    ): Map<LinkTarget, List<Link>>

    /** The keys of the entities that a Fact of an Indexing Run after the Rebuild marker touched, page by page. */
    fun touchedEntities(
        projectId: ProjectId,
        cursor: ListCursor?,
        pageSize: Int,
    ): KeyPage

    /** Every Fact of each entity, for the replay of a Rebuild. */
    fun facts(
        projectId: ProjectId,
        entities: Set<EntityKey>,
    ): Map<EntityKey, List<Fact>>

    /**
     * Writes one chunk of a Rebuild in one transaction. Throws, and writes nothing, when the Indexing Run or the Rebuild
     * on its own is not active any more.
     */
    fun writeChunk(
        chunk: ProjectionChunk,
        work: ActiveWork,
    )
}
