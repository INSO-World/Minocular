package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TestResultTest {
    private val testCase = TestCase.Key(SourceId("C"), "unit", "LoginTest", "rejectsBadPassword")

    @Test
    fun `a test result key holds its pipeline run and its test case and has the kind test result`() {
        val key = TestResult.Key(PipelineRun.Key(SourceId("C"), "77012"), testCase)
        assertEquals(PipelineRun.Key(SourceId("C"), "77012"), key.pipelineRun)
        assertEquals(testCase, key.testCase)
        assertEquals(EntityKind.TEST_RESULT, key.kind)
    }

    @Test
    fun `two test results of one test case in two pipeline runs have unequal keys`() {
        assertNotEquals(
            TestResult.Key(PipelineRun.Key(SourceId("C"), "77012"), testCase),
            TestResult.Key(PipelineRun.Key(SourceId("C"), "77013"), testCase),
        )
    }

    @Test
    fun `a test result holds its outcome, its duration and its failure message`() {
        val project = ProjectId("P")
        val key = TestResult.Key(PipelineRun.Key(SourceId("C"), "77012"), testCase)
        val result = TestResult(project, key, "failed", Duration.ofMillis(410), "expected 401 but was 500")
        assertEquals(Iid.of(project), result.iid.project)
        assertEquals("failed", result.outcome)
        assertEquals(Duration.ofMillis(410), result.duration)
        assertEquals("expected 401 but was 500", result.failureMessage)
    }
}
