package at.ac.inso.busy.binocular.core.qa.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.Value
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class QualityAnalysisTest {
    @Test
    fun `a quality analysis key holds its source and provider key and has the kind quality analysis`() {
        val key = QualityAnalysis.Key(SourceId("Q"), "AX-1")
        assertEquals(SourceId("Q"), key.sourceId)
        assertEquals("AX-1", key.providerKey)
        assertEquals(EntityKind.QUALITY_ANALYSIS, key.kind)
    }

    @Test
    fun `a blank provider key is rejected`() {
        assertFailsWith<IllegalArgumentException> { QualityAnalysis.Key(SourceId("Q"), " ") }
    }

    @Test
    fun `a quality analysis holds its quality gate status, its measures and its commit`() {
        val project = ProjectId("P")
        val analysis =
            QualityAnalysis(
                project,
                QualityAnalysis.Key(SourceId("Q"), "AX-1"),
                "OK",
                mapOf("coverage" to Value.Numeric(BigDecimal("81.20"))),
                Commit.Key("abc123")
            )
        assertEquals(Iid.of(project), analysis.iid.project)
        assertEquals("OK", analysis.qualityGateStatus)
        assertEquals(mapOf("coverage" to Value.Numeric(BigDecimal("81.2"))), analysis.measures)
        assertEquals(Commit.Key("abc123"), analysis.runsFor)
    }
}
