package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ListQueryTest {
    private val timeRange =
        TimeRange(Instant.parse("2026-11-01T00:00:00Z"), Instant.parse("2026-11-08T00:00:00Z"))

    private fun query(pageSize: Int = 50) = ListQuery(ProjectId("P"), EntityKind.ISSUE, timeRange, pageSize)

    @Test
    fun `a page size of zero is rejected`() {
        assertFailsWith<IllegalArgumentException> { query(pageSize = 0) }
    }

    @Test
    fun `a page size of one is accepted`() {
        assertEquals(1, query(pageSize = 1).pageSize)
    }

    @Test
    fun `attribute link filter and cursor default to none`() {
        val query = query()
        assertNull(query.attribute)
        assertNull(query.linkFilter)
        assertNull(query.cursor)
    }

    @Test
    fun `the query keeps every property`() {
        val sprint = TestKey(EntityKind.SPRINT, "4711")
        val query =
            ListQuery(
                projectId = ProjectId("P"),
                entityKind = EntityKind.ISSUE,
                timeRange = timeRange,
                pageSize = 50,
                attribute = CanonicalAttribute("state"),
                linkFilter = LinkFilter(CanonicalAttribute("planned in"), sprint),
                cursor = ListCursor("2026-11-03T09:12Z|SHOP-123"),
            )
        assertEquals(ProjectId("P"), query.projectId)
        assertEquals(EntityKind.ISSUE, query.entityKind)
        assertEquals(timeRange, query.timeRange)
        assertEquals(50, query.pageSize)
        assertEquals(CanonicalAttribute("state"), query.attribute)
        assertEquals(LinkFilter(CanonicalAttribute("planned in"), sprint), query.linkFilter)
        assertEquals(ListCursor("2026-11-03T09:12Z|SHOP-123"), query.cursor)
    }
}
