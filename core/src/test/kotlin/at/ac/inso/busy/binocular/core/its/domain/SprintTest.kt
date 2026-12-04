package at.ac.inso.busy.binocular.core.its.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class SprintTest {
    @Test
    fun `a sprint key holds its source and provider id and has the kind sprint`() {
        val sourceId = SourceId("jira-its")
        val key = Sprint.Key(sourceId, "4711")
        assertEquals(sourceId, key.sourceId)
        assertEquals("4711", key.providerId)
        assertEquals(EntityKind.SPRINT, key.kind)
    }

    @Test
    fun `a blank provider id is rejected`() {
        assertFailsWith<IllegalArgumentException> { Sprint.Key(SourceId("jira-its"), " ") }
        assertFailsWith<IllegalArgumentException> { Sprint.Key(SourceId("jira-its"), "") }
    }

    @Test
    fun `a provider id that is not blank is accepted`() {
        assertEquals("4712", Sprint.Key(SourceId("jira-its"), "4712").providerId)
    }

    @Test
    fun `two sprint keys of the same provider id from two sources are unequal`() {
        assertNotEquals(Sprint.Key(SourceId("jira-its"), "4711"), Sprint.Key(SourceId("gitlab-its"), "4711"))
    }

    @Test
    fun `two sprint keys of one source and provider id are equal`() {
        assertEquals(Sprint.Key(SourceId("jira-its"), "4711"), Sprint.Key(SourceId("jira-its"), "4711"))
    }

    @Test
    fun `a sprint holds its iid, its key and its values`() {
        val project = ProjectId("P")
        val start = Instant.parse("2026-11-02T08:00:00.000Z")
        val end = Instant.parse("2026-11-16T08:00:00.000Z")
        val sprint = Sprint(project, Sprint.Key(SourceId("jira-its"), "4711"), "Sprint 12", start, end, "closed", true)
        assertEquals(Iid.of(project), sprint.iid.project)
        assertEquals("Sprint 12", sprint.name)
        assertEquals(start, sprint.start)
        assertEquals(end, sprint.end)
        assertEquals("closed", sprint.state)
        assertEquals(true, sprint.present)
        assertFailsWith<IllegalArgumentException> { sprint.copy(start = start.plusNanos(1)) }
        assertFailsWith<IllegalArgumentException> { sprint.copy(end = end.plusNanos(1)) }
    }
}
