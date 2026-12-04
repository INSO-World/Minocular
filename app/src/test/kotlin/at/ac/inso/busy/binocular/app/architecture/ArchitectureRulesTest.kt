package at.ac.inso.busy.binocular.app.architecture

import com.tngtech.archunit.core.importer.ClassFileImporter
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Proves the rules against fixtures: the valid fixture breaks no rule, and the invalid fixture breaks every rule.
 * Without this, a rule that never fires would pass on an empty `core` and stay unnoticed.
 */
class ArchitectureRulesTest {
    private val fixture = "at.ac.inso.busy.binocular.app.architecture.fixture"
    private val areas = ArchitectureTest.domainAreas(ArchitectureTest.repoRoot)

    @TestFactory
    fun `the valid fixture breaks no rule`(): List<DynamicTest> {
        val classes = ClassFileImporter().importPackages("$fixture.valid")
        return ArchitectureRules("$fixture.valid", areas).all.map { (name, rule) ->
            DynamicTest.dynamicTest(name) { rule.check(classes) }
        }
    }

    @TestFactory
    fun `the invalid fixture breaks every rule`(): List<DynamicTest> {
        val classes = ClassFileImporter().importPackages("$fixture.invalid")
        return ArchitectureRules("$fixture.invalid", areas).all.map { (name, rule) ->
            DynamicTest.dynamicTest(name) { assertFailsWith<AssertionError> { rule.check(classes) } }
        }
    }

    @Test
    fun `a port signature uses neither Result nor Pair`() {
        val classes = ClassFileImporter().importPackages("$fixture.invalid")
        val rule = ArchitectureRules("$fixture.invalid", areas).all.getValue("core 2: port signatures use domain types")
        val violations = rule.evaluate(classes).failureReport.details
        listOf("java.lang.Object", "kotlin.Result", "kotlin.Pair").forEach { type ->
            assertTrue(violations.any { it.endsWith("uses $type") }, "no violation names $type: $violations")
        }
    }
}
