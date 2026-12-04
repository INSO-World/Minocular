package at.ac.inso.busy.binocular.core.links.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class MentionTest {
    private val issueNumber = MentionTarget.Number(SourceId("github-its"), "12")

    private val changeRequest = MentionTarget.Entity(TestKey(EntityKind.CHANGE_REQUEST, "!214"))

    @Test
    fun `a mention holds its keyword and its number target of the github its source`() {
        val mention = Mention("fixes", issueNumber)
        assertEquals("fixes", mention.keyword)
        assertEquals(issueNumber, mention.target)
        assertEquals(SourceId("github-its"), (mention.target as MentionTarget.Number).sourceId)
    }

    @Test
    fun `a mention of an entity target holds that entity and no keyword`() {
        val mention = Mention(null, changeRequest)
        assertNull(mention.keyword)
        assertEquals(TestKey(EntityKind.CHANGE_REQUEST, "!214"), (mention.target as MentionTarget.Entity).key)
    }

    @Test
    fun `a blank keyword is rejected`() {
        assertFailsWith<IllegalArgumentException> { Mention("", issueNumber) }
        assertFailsWith<IllegalArgumentException> { Mention(" ", issueNumber) }
    }

    @Test
    fun `a mention that differs in one property is unequal`() {
        val mention = Mention("fixes", issueNumber)
        val others =
            listOf(
                Mention("closes", issueNumber),
                Mention("fixes", changeRequest),
                Mention(null, issueNumber),
            )
        others.forEach { other ->
            assertNotEquals(other, mention)
        }
    }

    @Test
    fun `a mention is unequal to a string`() {
        assertNotEquals<Any>(Mention("fixes", issueNumber), "fixes #12")
    }
}
