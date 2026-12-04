package at.ac.inso.busy.binocular.core.recording.domain

import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The half-open range [from, until) of the points in time that a list of entities filters by.
 */
class TimeRange(
    from: Instant,
    until: Instant,
) {
    val from: Instant = from.truncatedTo(ChronoUnit.MILLIS)
    val until: Instant = until.truncatedTo(ChronoUnit.MILLIS)

    init {
        require(this.from < this.until) { "a TimeRange must end after it starts" }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is TimeRange && from == other.from && until == other.until
    }

    override fun hashCode(): Int = listOf(from, until).hashCode()

    override fun toString(): String = "TimeRange(from=$from, until=$until)"
}
