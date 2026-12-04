package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class FactTest {
    private val issue = TestKey(EntityKind.ISSUE, "SHOP-123")

    private fun aSourceRef(id: String) = SourceRef(ProjectId("P"), SourceId(id))

    private fun fact(
        source: SourceRef = aSourceRef("gitlab-its"),
        entity: EntityKey = issue,
        attribute: Attribute = CanonicalAttribute("status"),
        value: Value = Value.Text("In Progress"),
        validFrom: Instant = Instant.parse("2026-11-03T09:12:00Z"),
        reportedOrObserved: ReportedOrObserved = ReportedOrObserved.Reported(ProviderStatementId("10023")),
        indexingRun: IndexingRunId = IndexingRunId("R7"),
    ) = Fact(source, entity, attribute, value, validFrom, reportedOrObserved, indexingRun)

    @Test
    fun `a fact holds all its properties`() {
        val fact = fact()
        assertEquals(SourceRef(ProjectId("P"), SourceId("gitlab-its")), fact.source)
        assertEquals(issue, fact.entity)
        assertEquals(CanonicalAttribute("status"), fact.attribute)
        assertEquals(Value.Text("In Progress"), fact.value)
        assertEquals(Instant.parse("2026-11-03T09:12:00Z"), fact.validFrom)
        assertEquals(ReportedOrObserved.Reported(ProviderStatementId("10023")), fact.reportedOrObserved)
        assertEquals(IndexingRunId("R7"), fact.indexingRun)
    }

    @Test
    fun `the point in time from which the value holds is truncated to milliseconds`() {
        val fact = fact(validFrom = Instant.parse("2026-11-02T07:00:00.123456Z"))
        assertEquals(Instant.parse("2026-11-02T07:00:00.123Z"), fact.validFrom)
    }

    @Test
    fun `two facts that differ only below the millisecond are equal with the same hash code`() {
        val earlier = fact(validFrom = Instant.parse("2026-11-02T07:00:00.123456Z"))
        val later = fact(validFrom = Instant.parse("2026-11-02T07:00:00.123999Z"))
        assertEquals(later, earlier)
        assertEquals(later.hashCode(), earlier.hashCode())
    }

    @Test
    fun `a fact that differs in one of the seven properties is unequal with a different hash code`() {
        val base = fact()
        val differsInOneProperty =
            listOf(
                fact(source = aSourceRef("github-its")),
                fact(entity = TestKey(EntityKind.ISSUE, "SHOP-124")),
                fact(attribute = CanonicalAttribute("state")),
                fact(value = Value.Text("Done")),
                fact(validFrom = Instant.parse("2026-11-03T09:13:00Z")),
                fact(reportedOrObserved = ReportedOrObserved.Observed()),
                fact(indexingRun = IndexingRunId("R8")),
            )
        differsInOneProperty.forEach { other ->
            assertNotEquals(other, base)
            assertNotEquals(other.hashCode(), base.hashCode())
        }
    }

    @Test
    fun `a fact is unequal to a string`() {
        assertNotEquals<Any>(fact(), "a fact")
    }

    @Test
    fun `the text of a fact names every property`() {
        assertEquals(
            "Fact(source=SourceRef(projectId=ProjectId(value=P), sourceId=SourceId(value=gitlab-its)), " +
                "entity=TestKey(kind=ISSUE, value=SHOP-123), " +
                "attribute=CanonicalAttribute(name=status, member=null), " +
                "value=Text(value=In Progress), " +
                "validFrom=2026-11-03T09:12:00Z, " +
                "reportedOrObserved=Reported(statementId=ProviderStatementId(value=10023)), " +
                "indexingRun=IndexingRunId(value=R7))",
            fact().toString(),
        )
    }
}
