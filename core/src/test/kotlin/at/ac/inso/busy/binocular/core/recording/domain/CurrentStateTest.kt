package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CurrentStateTest {
    private val issue = TestKey(EntityKind.ISSUE, "SHOP-123")

    private val status = CurrentValue(SourceId("jira-its"), CanonicalAttribute("status"), Value.Text("In Progress"))

    @Test
    fun `the current state keeps every property`() {
        val state = CurrentState(issue, listOf(status), true)
        assertEquals(issue, state.entity)
        assertEquals(listOf(status), state.values)
        assertTrue(state.hasTruncatedHistory)
    }

    @Test
    fun `two current states of the same properties are equal and of other properties unequal`() {
        val state = CurrentState(issue, listOf(status), false)
        assertEquals(CurrentState(issue, listOf(status), false), state)
        assertNotEquals(CurrentState(TestKey(EntityKind.ISSUE, "SHOP-124"), listOf(status), false), state)
        assertNotEquals(CurrentState(issue, listOf(), false), state)
        assertFalse(CurrentState(issue, listOf(status), false).hasTruncatedHistory)
        assertNotEquals(CurrentState(issue, listOf(status), true), state)
    }
}
