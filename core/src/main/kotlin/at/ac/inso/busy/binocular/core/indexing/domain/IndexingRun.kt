// The start, the lease and the end of one Indexing Run. Ports that use the types of this file: `CancelIndexingRun`, `RunRegistry`, `StartIndexingRun`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Instant
import java.time.temporal.ChronoUnit

/** Either full or incremental, always within the Project's Index window. */
enum class RunMode { FULL, INCREMENTAL }

/** The Source kinds that an Indexing Run reads. */
@JvmInline
value class SelectedSourceKinds(
    val kinds: Set<SourceKind>,
) {
    init {
        require(kinds.isNotEmpty()) { "an Indexing Run selects at least one Source kind" }
    }
}

/**
 * The result of a start of an Indexing Run: [UnknownProject] before any begin, or else the answer of the begin, a [RunBegin]
 * (`use-cases.md`, row "Start an Indexing Run").
 */
sealed interface RunStart {
    /**
     * The run began. [window] is the Index window that the run reads, which the store sets in the begin: the requested Index
     * window, or, when the start names none, the stored Index window of the Project, which is all history for a Project without
     * data (ADR 0005; `ports.md`, row `RunRegistry`).
     */
    data class Started(
        val runId: IndexingRunId,
        val window: IndexWindow,
    ) : RunBegin

    /** The ProjectCatalog holds no Project with the id, so `core` called no begin, and no Indexing Run began. */
    data class UnknownProject(
        val projectId: ProjectId,
    ) : RunStart

    /** Another Indexing Run or Rebuild on its own holds the Project. */
    data class AlreadyActive(
        val active: ActiveWork,
    ) : RunBegin

    /** The requested Index window differs from the stored one, so only a Reset with the Reset code may proceed. */
    data class WindowMismatch(
        val storedWindow: IndexWindow,
        val requestedWindow: IndexWindow,
        val deletions: List<SourceDeletion>,
        val kindsToReindex: Set<SourceKind>,
        val resetCode: ResetCode,
    ) : RunBegin {
        init {
            require(deletions.map { it.sourceId }.distinct().size == deletions.size) { "every Source appears once in a WindowMismatch" }
        }
    }
}

/**
 * The answer of `RunRegistry.beginIndexingRun`: every [RunStart] except [RunStart.UnknownProject]. `core` loads the Project from
 * the ProjectCatalog before the begin, so only `core` decides that a Project is unknown, and a store cannot answer it.
 */
sealed interface RunBegin : RunStart

/** The end of an Indexing Run: completed, cancelled by a Cancellation, failed, or ended by an Interruption. */
enum class RunEnd { COMPLETED, CANCELLED, FAILED, INTERRUPTED }

/** The claim one active Indexing Run or Rebuild on its own holds on its Project, from the last renewal to its end. */
class RunLease(
    renewedAt: Instant,
    until: Instant,
) {
    val renewedAt: Instant = renewedAt.truncatedTo(ChronoUnit.MILLIS)
    val until: Instant = until.truncatedTo(ChronoUnit.MILLIS)

    init {
        require(this.renewedAt < this.until) { "a Run lease must end after its last renewal" }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is RunLease && fields() == other.fields()
    }

    override fun hashCode(): Int = fields().hashCode()

    override fun toString(): String = "RunLease(renewedAt=$renewedAt, until=$until)"

    private fun fields() = listOf(renewedAt, until)
}

/** What holds a Project: the active Indexing Run or the active Rebuild on its own. */
sealed interface ActiveWork {
    /** The active Indexing Run. */
    data class Run(
        val runId: IndexingRunId,
    ) : ActiveWork

    /** The active Rebuild on its own. */
    data class Rebuild(
        val rebuildId: RebuildId,
    ) : ActiveWork
}

/** The answer to an update of the run snapshot; after LEASE_LOST the run is not active any more and stops at once. */
enum class RunControl { CONTINUE, CANCELLATION_REQUESTED, LEASE_LOST }

/** The result of a Cancellation request. */
sealed interface CancelResult {
    /** The Indexing Run is active and stops at the next checkpoint-safe boundary. */
    data object Cancelling : CancelResult

    /** No Indexing Run with that id is active. */
    data object NotActive : CancelResult
}
