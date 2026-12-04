// The outcome of an outbound call to a Provider. Ports that use the types of this file: `CiSource`, `ItsSource`, `TestSource`, `VcsSource`.
package at.ac.inso.busy.binocular.core.indexing.domain

import java.time.Instant
import java.time.temporal.ChronoUnit

/** An outcome of an outbound call that `core` understands: ADR 0007, row 2. */
sealed interface CallOutcome {
    /** The Provider asks to wait until the point in time. */
    class Throttled(
        until: Instant,
    ) : CallOutcome {
        val until: Instant = until.truncatedTo(ChronoUnit.MILLIS)

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            return other is Throttled && fields() == other.fields()
        }

        override fun hashCode(): Int = fields().hashCode()

        override fun toString(): String = "Throttled(until=$until)"

        private fun fields() = listOf(until)
    }

    /** The Provider refuses the credentials. */
    data object Unauthorized : CallOutcome

    /** The Provider does not answer. */
    data object Unavailable : CallOutcome
}

/** The result of one outbound call: the value, or the Call outcome that explains the failure. */
sealed interface CallResult<out T> {
    /** The call answered with the value. */
    data class Success<out T>(
        val value: T,
    ) : CallResult<T>

    /** The call failed with the Call outcome. */
    data class Failure(
        val outcome: CallOutcome,
    ) : CallResult<Nothing>
}

/** The result of a Source connection test. */
sealed interface TestSourceResult {
    /** The Provider of the Source answered the connection test. */
    data object Reachable : TestSourceResult

    /** The connection test failed with the Call outcome the Source port returned. */
    data class Failed(
        val outcome: CallOutcome,
    ) : TestSourceResult
}
