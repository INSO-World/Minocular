// The result of a Source connection test. Ports that use the types of this file: `TestSource`.
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceRef

/**
 * The result of the inbound port `TestSource`: `use-cases.md`, row "Test a Source's connection". The result of an inbound use case
 * (ADR 0007, row 1): [Reachable] is the success, and [Failed] and [UnknownSource] are the expected outcomes. [Failed] carries the
 * Call outcome of the connection test (ADR 0007, amendment of 2026-12-10).
 */
sealed interface TestSourceResult {
    /** The Provider of the Source answered the connection test. */
    data object Reachable : TestSourceResult

    /** The connection test failed with the Call outcome that the Source port returned. */
    data class Failed(
        val outcome: CallOutcome,
    ) : TestSourceResult

    /**
     * The ProjectCatalog holds no Project with the Project id of [source], or the Project with the Project id of [source] holds no
     * Source with the Source id of [source], so no connection test ran. The Operator types both ids.
     */
    data class UnknownSource(
        val source: SourceRef,
    ) : TestSourceResult
}
