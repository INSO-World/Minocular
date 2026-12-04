// The Index window, the Reset and the Source state. Ports that use the types of this file: `CiSource`, `ItsSource`, `RunRegistry`, `RunStatusReader`, `StartIndexingRun`, `VcsSource`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.HexFormat

/** The date range a Project's indexed data covers: a start with an optional end, or all history. */
sealed interface IndexWindow {
    /** The Index window that covers all history. */
    data object AllHistory : IndexWindow

    /** The half-open range [start, end) of an Index window; no `end` leaves the window open. */
    class Range(
        start: Instant,
        end: Instant?,
    ) : IndexWindow {
        val start: Instant = start.truncatedTo(ChronoUnit.MILLIS)
        val end: Instant? = end?.truncatedTo(ChronoUnit.MILLIS)

        init {
            require(this.end == null || this.start < this.end) { "an Index window must end after it starts" }
        }

        companion object {
            private const val SECONDS_PER_DAY = 86_400L

            fun fromDates(
                since: LocalDate,
                until: LocalDate?,
            ): Range = Range(startOfDay(since), until?.let { startOfDay(it.plusDays(1)) })

            private fun startOfDay(date: LocalDate): Instant = Instant.ofEpochSecond(date.toEpochDay() * SECONDS_PER_DAY)
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            return other is Range && fields() == other.fields()
        }

        override fun hashCode(): Int = fields().hashCode()

        override fun toString(): String = "Range(start=$start, end=$end)"

        private fun fields() = listOf(start, end)
    }
}

/** The opaque code a rejected run returns, which a second run presents to confirm the Reset. */
data class ResetCode(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "ResetCode must not be blank" }
    }

    companion object {
        /** The only derivation of a Reset code: a `RunRegistry` calls the function inside its atomic begin and compares (ADR 0005). */
        fun of(
            projectId: ProjectId,
            storedWindow: IndexWindow,
            requestedWindow: IndexWindow,
            latestRunId: IndexingRunId,
        ): ResetCode {
            val parts = listOf(projectId.value) + parts(storedWindow) + parts(requestedWindow) + latestRunId.value
            return ResetCode(HexFormat.of().formatHex(Iid.sha256(parts), 0, BYTES))
        }

        // The fields of the window, not its toString(): a change of toString() must not change a Reset code.
        private fun parts(window: IndexWindow): List<String> =
            when (window) {
                IndexWindow.AllHistory -> listOf("all history")
                is IndexWindow.Range -> listOf("range", "${window.start}", window.end?.toString().orEmpty())
            }

        private const val BYTES = 8
    }
}

/** What a Reset would delete of one Source, with the kind and the Source state of the Source. */
data class SourceDeletion(
    val sourceId: SourceId,
    val kind: SourceKind,
    val state: SourceState,
    val facts: Long,
    val checkpoints: Long,
    val runRecords: Long,
) {
    init {
        require(facts >= 0) { "facts must not be negative: $facts" }
        require(checkpoints >= 0) { "checkpoints must not be negative: $checkpoints" }
        require(runRecords >= 0) { "runRecords must not be negative: $runRecords" }
    }
}

/** Where a Source stands for the Project's Index window. */
sealed interface SourceState {
    /** Nothing of the Source is stored. */
    data object NotIndexed : SourceState

    /** Data of the Source is stored, but no run has completed the Source. */
    data object Incomplete : SourceState

    /** A run read the Source completely; the data is complete as of the As-of time. */
    class Indexed(
        asOf: Instant,
    ) : SourceState {
        val asOf: Instant = asOf.truncatedTo(ChronoUnit.MILLIS)

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            return other is Indexed && fields() == other.fields()
        }

        override fun hashCode(): Int = fields().hashCode()

        override fun toString(): String = "Indexed(asOf=$asOf)"

        private fun fields() = listOf(asOf)
    }
}
