package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * An immutable statement, recorded from one Source, that one attribute of one entity has one value
 * from one point in time.
 */
class Fact(
    val source: SourceRef,
    val entity: EntityKey,
    val attribute: Attribute,
    val value: Value,
    validFrom: Instant,
    val reportedOrObserved: ReportedOrObserved,
    val indexingRun: IndexingRunId,
) {
    val validFrom: Instant = validFrom.truncatedTo(ChronoUnit.MILLIS)

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is Fact && fields() == other.fields()
    }

    override fun hashCode(): Int = fields().hashCode()

    override fun toString(): String =
        "Fact(source=$source, entity=$entity, attribute=$attribute, value=$value, validFrom=$validFrom, " +
            "reportedOrObserved=$reportedOrObserved, indexingRun=$indexingRun)"

    private fun fields() = listOf(source, entity, attribute, value, validFrom, reportedOrObserved, indexingRun)
}
