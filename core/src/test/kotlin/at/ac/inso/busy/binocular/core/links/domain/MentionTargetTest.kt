package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class MentionTargetTest {
    private val number = MentionTarget.Number(SourceId("github-its"), "12")

    private val changeRequest = TestKey(EntityKind.CHANGE_REQUEST, "!214")

    @Test
    fun `a number target holds its source and its number`() {
        assertEquals(SourceId("github-its"), number.sourceId)
        assertEquals("12", number.number)
    }

    @Test
    fun `a number target with a blank number is rejected`() {
        assertFailsWith<IllegalArgumentException> { MentionTarget.Number(SourceId("github-its"), "") }
        assertFailsWith<IllegalArgumentException> { MentionTarget.Number(SourceId("github-its"), " ") }
    }

    @Test
    fun `an entity target holds the key of the entity`() {
        val target = MentionTarget.Entity(changeRequest)
        assertEquals(changeRequest, target.key)
    }

    @Test
    fun `a mention target of each kind is equal to the same and unequal to the others`() {
        val same: MentionTarget = MentionTarget.Number(SourceId("github-its"), "12")
        val otherSource: MentionTarget = MentionTarget.Number(SourceId("gitlab-its"), "12")
        val otherNumber: MentionTarget = MentionTarget.Number(SourceId("github-its"), "13")
        val entity: MentionTarget = MentionTarget.Entity(changeRequest)
        assertEquals(same, number)
        assertEquals(same.hashCode(), number.hashCode())
        assertNotEquals(otherSource, number)
        assertNotEquals(otherNumber, number)
        assertNotEquals(entity, number)
        assertNotEquals<Any>(number, "12")
    }
}
