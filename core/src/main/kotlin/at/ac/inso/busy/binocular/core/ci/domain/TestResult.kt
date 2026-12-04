package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import java.time.Duration

/**
 * The outcome of one Test case in one Pipeline Run (`CONTEXT.md`, Test result). Proposal: goal G17 of `vision.md`.
 * Null: no Fact states the value yet (ADR 0008).
 */
data class TestResult(
    override val project: ProjectId,
    override val key: Key,
    /** The outcome as the test report states the outcome, such as `passed`, `failed` or `skipped`. */
    val outcome: String?,
    val duration: Duration?,
    val failureMessage: String?,
) : Entity<TestResult.Key>() {
    /** The key of a Test result: the Pipeline Run, the target of the Link "part of", and the Test case, the target of the Link "result of". */
    data class Key(
        val pipelineRun: PipelineRun.Key,
        val testCase: TestCase.Key,
    ) : EntityKey {
        override val kind: EntityKind get() = EntityKind.TEST_RESULT

        override val canonicalParts: List<String> get() = pipelineRun.canonicalParts + testCase.canonicalParts
    }
}
