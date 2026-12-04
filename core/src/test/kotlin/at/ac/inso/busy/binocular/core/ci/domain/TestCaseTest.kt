package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TestCaseTest {
    private val source = SourceId("C")

    @Test
    fun `a test case key holds its source, suite, class and test name and has the kind test case`() {
        val key = TestCase.Key(source, "unit", "LoginTest", "rejectsBadPassword")
        assertEquals(source, key.sourceId)
        assertEquals("unit", key.suiteName)
        assertEquals("LoginTest", key.className)
        assertEquals("rejectsBadPassword", key.testName)
        assertEquals(EntityKind.TEST_CASE, key.kind)
    }

    @Test
    fun `a test case without a class name is accepted`() {
        assertEquals("", TestCase.Key(source, "unit", "", "rejectsBadPassword").className)
    }

    @Test
    fun `whitespace around a class name is rejected`() {
        assertFailsWith<IllegalArgumentException> { TestCase.Key(source, "unit", "  ", "rejectsBadPassword") }
        assertFailsWith<IllegalArgumentException> { TestCase.Key(source, "unit", "LoginTest ", "rejectsBadPassword") }
    }

    @Test
    fun `a blank suite or test name is rejected`() {
        assertFailsWith<IllegalArgumentException> { TestCase.Key(source, " ", "LoginTest", "rejectsBadPassword") }
        assertFailsWith<IllegalArgumentException> { TestCase.Key(source, "unit", "LoginTest", " ") }
    }

    @Test
    fun `a test case holds its iid, its key and whether it is present`() {
        val project = ProjectId("P")
        val key = TestCase.Key(source, "unit", "LoginTest", "rejectsBadPassword")
        val case = TestCase(project, key, present = false)
        assertEquals(Iid.of(project), case.iid.project)
        assertEquals(key, case.key)
        assertEquals(false, case.present)
    }
}
