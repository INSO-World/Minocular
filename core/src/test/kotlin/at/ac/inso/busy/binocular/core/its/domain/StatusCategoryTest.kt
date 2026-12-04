package at.ac.inso.busy.binocular.core.its.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class StatusCategoryTest {
    @Test
    fun `the three shipped values hold the names of the glossary`() {
        assertEquals("to do", StatusCategory.TO_DO.name)
        assertEquals("in progress", StatusCategory.IN_PROGRESS.name)
        assertEquals("done", StatusCategory.DONE.name)
    }

    @Test
    fun `a blank name is rejected`() {
        assertFailsWith<IllegalArgumentException> { StatusCategory(" ") }
        assertFailsWith<IllegalArgumentException> { StatusCategory("") }
    }

    @Test
    fun `a name that is not blank is accepted`() {
        assertEquals("blocked", StatusCategory("blocked").name)
    }

    @Test
    fun `a fourth value differs from the three shipped values`() {
        val blocked = StatusCategory("blocked")
        assertNotEquals(StatusCategory.TO_DO, blocked)
        assertNotEquals(StatusCategory.IN_PROGRESS, blocked)
        assertNotEquals(StatusCategory.DONE, blocked)
    }

    @Test
    fun `two values of one name are equal`() {
        assertEquals(StatusCategory("to do"), StatusCategory.TO_DO)
    }
}
