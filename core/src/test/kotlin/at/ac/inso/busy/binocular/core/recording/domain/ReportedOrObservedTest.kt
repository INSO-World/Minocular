package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Proves the rules of `ReportedOrObserved`, among them invariant 8 of recording.md, section "Invariants".
 */
class ReportedOrObservedTest {
    @Test
    fun `a reported fact keeps its statement id and the kind reported`() {
        val reported = ReportedOrObserved.Reported(ProviderStatementId("10023"))
        assertEquals(ProviderStatementId("10023"), reported.statementId)
        assertEquals(FactKind.REPORTED, reported.kind)
    }

    @Test
    fun `constructing a Reported fact without the Provider's own id fails to compile or fails at construction`() {
        assertFailsWith<IllegalArgumentException> { ReportedOrObserved.Reported(ProviderStatementId("")) }
    }

    @Test
    fun `an observed fact is no baseline fact and has the kind observed`() {
        val observed = ReportedOrObserved.Observed()
        assertFalse(observed.isBaseline)
        assertEquals(FactKind.OBSERVED, observed.kind)
    }

    @Test
    fun `a baseline fact is an observed fact`() {
        val baseline = ReportedOrObserved.Observed(isBaseline = true)
        assertTrue(baseline.isBaseline)
        assertEquals(FactKind.OBSERVED, baseline.kind)
    }
}
