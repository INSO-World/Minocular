package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReportedOrObservedTest {
    @Test
    fun `a reported fact keeps its statement id and the kind reported`() {
        val reported = ReportedOrObserved.Reported(ProviderStatementId("10023"))
        assertEquals(ProviderStatementId("10023"), reported.statementId)
        assertEquals(FactKind.REPORTED, reported.kind)
    }

    @Test
    fun `a reported fact with a blank statement id is rejected`() {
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
