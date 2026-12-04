package at.ac.inso.busy.binocular.core.recording.domain

/**
 * How a Fact came to be: the Provider stated it, or `core` derived it from what the Indexing Run saw.
 */
sealed interface ReportedOrObserved {
    val kind: FactKind

    /** A Reported fact: the Provider states it and carries its own id of the statement. */
    data class Reported(
        val statementId: ProviderStatementId
    ) : ReportedOrObserved {
        override val kind: FactKind get() = FactKind.REPORTED
    }

    /** An Observed fact: `core` derives it from a value that differs from the latest known value. */
    data class Observed(
        val isBaseline: Boolean = false
    ) : ReportedOrObserved {
        override val kind: FactKind get() = FactKind.OBSERVED
    }
}
