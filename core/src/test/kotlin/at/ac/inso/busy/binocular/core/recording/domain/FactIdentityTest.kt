package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class FactIdentityTest {
    private val digest = ValueDigest(ByteArray(32) { 7 })

    private fun aSourceRef(id: String) = SourceRef(ProjectId("P"), SourceId(id))

    private fun identity(
        source: SourceRef = aSourceRef("jira-its"),
        entity: EntityKey = TestKey(EntityKind.ISSUE, "SHOP-123"),
        attribute: Attribute = CanonicalAttribute("status"),
        valueDigest: ValueDigest = digest,
        validFrom: Instant = Instant.parse("2026-11-03T09:12:00Z"),
        kind: FactKind = FactKind.REPORTED,
        statementId: ProviderStatementId? = ProviderStatementId("10023"),
    ) = FactIdentity(source, entity, attribute, valueDigest, validFrom, kind, statementId)

    @Test
    fun `the fact identity of row 1 of recording md holds every field`() {
        val identity = identity()
        assertEquals(SourceRef(ProjectId("P"), SourceId("jira-its")), identity.source)
        assertEquals(TestKey(EntityKind.ISSUE, "SHOP-123"), identity.entity)
        assertEquals(CanonicalAttribute("status"), identity.attribute)
        assertEquals(ValueDigest(ByteArray(32) { 7 }), identity.valueDigest)
        assertEquals(Instant.parse("2026-11-03T09:12:00Z"), identity.validFrom)
        assertEquals(FactKind.REPORTED, identity.kind)
        assertEquals(ProviderStatementId("10023"), identity.statementId)
    }

    @Test
    fun `a reported fact identity without a statement id is rejected`() {
        assertFailsWith<IllegalArgumentException> { identity(statementId = null) }
    }

    @Test
    fun `an observed fact identity with a statement id is rejected`() {
        assertFailsWith<IllegalArgumentException> { identity(kind = FactKind.OBSERVED) }
    }

    @Test
    fun `an observed fact identity without a statement id is accepted`() {
        val identity = identity(kind = FactKind.OBSERVED, statementId = null)
        assertEquals(FactKind.OBSERVED, identity.kind)
        assertNull(identity.statementId)
    }

    @Test
    fun `the valid from is truncated to milliseconds`() {
        val identity = identity(validFrom = Instant.parse("2026-11-03T09:12:00.123456Z"))
        assertEquals(Instant.parse("2026-11-03T09:12:00.123Z"), identity.validFrom)
    }

    @Test
    fun `two fact identities that differ only below the millisecond are equal with the same hash code`() {
        val earlier = identity(validFrom = Instant.parse("2026-11-03T09:12:00.123456Z"))
        val later = identity(validFrom = Instant.parse("2026-11-03T09:12:00.123999Z"))
        assertEquals(later, earlier)
        assertEquals(later.hashCode(), earlier.hashCode())
    }

    @Test
    fun `a fact identity that differs in one of the seven fields is unequal with a different hash code`() {
        val base = identity()
        val differsInOneField =
            listOf(
                identity(source = aSourceRef("github-its")),
                identity(entity = TestKey(EntityKind.ISSUE, "SHOP-124")),
                identity(attribute = CanonicalAttribute("state")),
                identity(valueDigest = ValueDigest(ByteArray(32) { 8 })),
                identity(validFrom = Instant.parse("2026-11-03T09:13:00Z")),
                identity(kind = FactKind.OBSERVED, statementId = null),
                identity(statementId = ProviderStatementId("10024")),
            )
        differsInOneField.forEach { other ->
            assertNotEquals(other, base)
            assertNotEquals(other.hashCode(), base.hashCode())
        }
    }

    @Test
    fun `a fact identity is unequal to a string`() {
        assertNotEquals<Any>(identity(), "a fact identity")
    }

    @Test
    fun `the text of a fact identity names every field`() {
        assertEquals(
            "FactIdentity(source=SourceRef(projectId=ProjectId(value=P), sourceId=SourceId(value=jira-its)), " +
                "entity=TestKey(kind=ISSUE, value=SHOP-123), " +
                "attribute=CanonicalAttribute(name=status, member=null), " +
                "valueDigest=ValueDigest(${"07".repeat(32)}), " +
                "validFrom=2026-11-03T09:12:00Z, " +
                "kind=REPORTED, " +
                "statementId=ProviderStatementId(value=10023))",
            identity().toString(),
        )
    }
}
