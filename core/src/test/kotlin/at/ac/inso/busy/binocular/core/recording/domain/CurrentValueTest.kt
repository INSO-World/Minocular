package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class CurrentValueTest {
    @Test
    fun `the current value keeps every property`() {
        val value = CurrentValue(SourceId("jira-its"), CanonicalAttribute("status"), Value.Text("In Progress"))
        assertEquals(SourceId("jira-its"), value.sourceId)
        assertEquals(CanonicalAttribute("status"), value.attribute)
        assertEquals(Value.Text("In Progress"), value.value)
    }

    @Test
    fun `two current values of the same properties are equal and of other properties unequal`() {
        val value = CurrentValue(SourceId("jira-its"), CanonicalAttribute("status"), Value.Text("In Progress"))
        assertEquals(
            CurrentValue(SourceId("jira-its"), CanonicalAttribute("status"), Value.Text("In Progress")),
            value,
        )
        assertNotEquals(CurrentValue(SourceId("github-its"), CanonicalAttribute("status"), Value.Text("In Progress")), value)
        assertNotEquals(CurrentValue(SourceId("jira-its"), CanonicalAttribute("state"), Value.Text("In Progress")), value)
        assertNotEquals(CurrentValue(SourceId("jira-its"), CanonicalAttribute("status"), Value.Text("Done")), value)
    }
}
