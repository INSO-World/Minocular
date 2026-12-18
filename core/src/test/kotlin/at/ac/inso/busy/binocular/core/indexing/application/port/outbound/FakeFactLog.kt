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
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

private const val NOT_USED = "an Indexing Run does not call this operation while it reads"

/** The Source of a batch: the Source of its first Fact, or else the Source of its Checkpoint. */
fun FactBatch.sourceId(): SourceId? = facts.firstOrNull()?.source?.sourceId ?: checkpoint?.sourceId

/**
 * A FactLog that stores each appended batch in memory, and throws at an append, and stores nothing, when the function `active` says
 * that the Indexing Run is not the active Indexing Run of its Project any more (ADR 0002, amendment "lost Run lease"). Each stored
 * append is written into the shared list of calls as "append". The fake accepts appends from several threads in parallel.
 */
class FakeFactLog(
    private val calls: MutableList<String>,
    private val active: () -> Boolean = { true },
) : FactLog {
    val appended: MutableList<FactBatch> = Collections.synchronizedList(mutableListOf())

    /** The Indexing Run of each stored batch, in the order of [appended]. */
    val runIds: MutableList<IndexingRunId> = Collections.synchronizedList(mutableListOf())

    /** Runs at the start of each append, on the thread of the append: it may wait, move the Clock or throw. */
    @Volatile
    var onAppend: (FactBatch) -> Unit = {}

    /** The largest number of appends that ran at the same time. */
    val maxParallelAppends = AtomicInteger()
    private val parallelAppends = AtomicInteger()
    private val appendsBySource = ConcurrentHashMap<SourceId, AtomicInteger>()

    private val attempts = AtomicInteger()
    private val attemptsBySource = ConcurrentHashMap<SourceId, AtomicInteger>()
    private val appendHooks = CopyOnWriteArrayList<AppendHook>()

    /** The number of stored appends of the Source. */
    fun appends(sourceId: SourceId): Int = appendsBySource[sourceId]?.get() ?: 0

    /** The number of stored appends of each Source, at the moment of the call. */
    fun appendCounts(): Map<SourceId, Int> = appendsBySource.mapValues { it.value.get() }

    /**
     * Runs the action once, on the thread of the append, at the start of the append with the number: the number counts the appends
     * of the Source when the Source is given, else every append, stored or not. The action may wait, record a Cancellation or throw.
     */
    fun beforeAppend(
        number: Int,
        source: SourceId? = null,
        action: () -> Unit,
    ) {
        appendHooks += AppendHook(number, source, action)
    }

    override fun append(
        batch: FactBatch,
        runId: IndexingRunId,
    ) {
        maxParallelAppends.accumulateAndGet(parallelAppends.incrementAndGet(), ::maxOf)
        try {
            val number = attempts.incrementAndGet()
            val numberOfSource = batch.sourceId()?.let { attemptsBySource.computeIfAbsent(it) { AtomicInteger() }.incrementAndGet() }
            onAppend(batch)
            appendHooks
                .filter { if (it.source == null) it.number == number else it.source == batch.sourceId() && it.number == numberOfSource }
                .forEach { it.action() }
            check(active()) { "Indexing Run ${runId.value} is not the active Indexing Run of its Project any more" }
            calls += "append"
            appended += batch
            runIds += runId
            batch.sourceId()?.let { appendsBySource.computeIfAbsent(it) { AtomicInteger() }.incrementAndGet() }
        } finally {
            parallelAppends.decrementAndGet()
        }
    }

    override fun blobs(
        projectId: ProjectId,
        keys: Set<Blob.Key>,
    ): Map<Blob.Key, Blob> = error(NOT_USED)

    override fun checkpoints(
        projectId: ProjectId,
        sourceId: SourceId,
    ): List<Checkpoint> = error(NOT_USED)

    override fun latestFacts(
        projectId: ProjectId,
        keys: Set<LatestFactKey>,
    ): Map<LatestFactKey, Fact> = error(NOT_USED)

    override fun commitStubs(
        projectId: ProjectId,
        commits: Set<Commit.Key>,
    ): Map<Commit.Key, CommitStub> = error(NOT_USED)

    override fun unresolvedLinks(
        projectId: ProjectId,
        targets: Set<LinkTarget>,
    ): Map<LinkTarget, List<Link>> = error(NOT_USED)

    override fun touchedEntities(
        projectId: ProjectId,
        cursor: ListCursor?,
        pageSize: Int,
    ): KeyPage = error(NOT_USED)

    override fun facts(
        projectId: ProjectId,
        entities: Set<EntityKey>,
    ): Map<EntityKey, List<Fact>> = error(NOT_USED)

    override fun writeChunk(
        chunk: ProjectionChunk,
        work: ActiveWork,
    ): Unit = error(NOT_USED)

    private class AppendHook(
        val number: Int,
        val source: SourceId?,
        val action: () -> Unit,
    )
}
