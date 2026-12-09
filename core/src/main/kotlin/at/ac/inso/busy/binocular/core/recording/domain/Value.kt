package at.ac.inso.busy.binocular.core.recording.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The value one Fact states: text, a number, a point in time, yes or no, a reference to an entity,
 * or the absent value.
 */
sealed interface Value {
    /**
     * Text, such as the title of an Issue; the empty string is a value. A text that holds a lone half of a UTF-16
     * character pair, such as U+D83D of the emoji U+1F600, has no UTF-8 bytes and is rejected (`recording.md`, section
     * "Encoding a value for its digest").
     */
    data class Text(
        val value: String
    ) : Value {
        init {
            require(Charsets.UTF_8.newEncoder().canEncode(value)) { "a text holds a lone half of a UTF-16 character pair" }
        }
    }

    /** A number; Jira returns the Story Points 5 as `5.0`, and the value is the number 5. */
    class Numeric(
        value: BigDecimal
    ) : Value {
        val value: BigDecimal = value.stripTrailingZeros()

        /** The plain decimal text of the value, never exponential: `50`, not `5E+1` (`recording.md`, section "Encoding a value for its digest"). */
        val plainText: String get() = value.toPlainString()

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            return other is Numeric && value == other.value
        }

        override fun hashCode(): Int = value.hashCode()

        override fun toString(): String = "Numeric(value=$value)"
    }

    /** A point in time, truncated to milliseconds. */
    class Timestamp(
        value: Instant
    ) : Value {
        val value: Instant = value.truncatedTo(ChronoUnit.MILLIS)

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            return other is Timestamp && value == other.value
        }

        override fun hashCode(): Int = value.hashCode()

        override fun toString(): String = "Timestamp(value=$value)"
    }

    /** The value yes or no, such as the value of the attribute `present`. */
    data class YesNo(
        val value: Boolean
    ) : Value

    /** A reference to another entity; the Fact that holds it is a Link. */
    data class Reference(
        val target: EntityKey
    ) : Value

    /** The absent value ∅ of a cleared attribute; ∅ is not the empty string. */
    data object Absent : Value
}
