package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * One automated test that the test reports of a CI Source name, such as `LoginTest.rejectsBadPassword` in the suite
 * `unit` (`CONTEXT.md`, Test case). Proposal: goal G17 of `vision.md`. Null: no Fact states the value yet (ADR 0008).
 */
data class TestCase(
    override val project: ProjectId,
    override val key: Key,
    val present: Boolean?,
) : Entity<TestCase.Key>() {
    /** The key of a Test case: the Source, the suite name, the class name, which a JUnit report may leave empty, and the test name. */
    data class Key(
        val sourceId: SourceId,
        val suiteName: String,
        val className: String,
        val testName: String,
    ) : EntityKey {
        init {
            require(suiteName.isNotBlank()) { "suiteName must not be blank" }
            require(className == className.trim()) { "className must have no whitespace at its start or its end" }
            require(testName.isNotBlank()) { "testName must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.TEST_CASE

        override val canonicalParts: List<String> get() = listOf(sourceId.value, suiteName, className, testName)
    }
}
