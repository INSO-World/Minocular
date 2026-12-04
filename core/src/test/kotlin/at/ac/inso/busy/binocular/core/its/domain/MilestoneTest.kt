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

class MilestoneTest {
    @Test
    fun `a milestone key holds its source and provider id and has the kind milestone`() {
        val sourceId = SourceId("gitlab-its")
        val key = Milestone.Key(sourceId, "311")
        assertEquals(sourceId, key.sourceId)
        assertEquals("311", key.providerId)
        assertEquals(EntityKind.MILESTONE, key.kind)
    }

    @Test
    fun `a blank provider id is rejected`() {
        assertFailsWith<IllegalArgumentException> { Milestone.Key(SourceId("gitlab-its"), " ") }
        assertFailsWith<IllegalArgumentException> { Milestone.Key(SourceId("gitlab-its"), "") }
    }

    @Test
    fun `a provider id that is not blank is accepted`() {
        assertEquals("312", Milestone.Key(SourceId("gitlab-its"), "312").providerId)
    }

    @Test
    fun `two milestone keys of the same provider id from two sources are unequal`() {
        assertNotEquals(Milestone.Key(SourceId("gitlab-its"), "311"), Milestone.Key(SourceId("github-its"), "311"))
    }

    @Test
    fun `two milestone keys of one source and provider id are equal`() {
        assertEquals(Milestone.Key(SourceId("gitlab-its"), "311"), Milestone.Key(SourceId("gitlab-its"), "311"))
    }

    @Test
    fun `a milestone holds its iid, its key and its values`() {
        val project = ProjectId("P")
        val milestone =
            Milestone(
                project,
                Milestone.Key(SourceId("gitlab-its"), "311"),
                "v2.0",
                Instant.parse("2026-12-31T00:00:00.000Z"),
                "active",
                true
            )
        assertEquals(Iid.of(project), milestone.iid.project)
        assertEquals("v2.0", milestone.title)
        assertEquals(Instant.parse("2026-12-31T00:00:00.000Z"), milestone.dueDate)
        assertEquals("active", milestone.state)
        assertEquals(true, milestone.present)
        assertFailsWith<IllegalArgumentException> { milestone.copy(dueDate = Instant.parse("2026-12-31T00:00:00.000001Z")) }
    }
}
