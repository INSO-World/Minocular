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

/**
 * Proves the rules of recording.md, section "Fact identity", and invariant 10 of recording.md, section "Invariants".
 */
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

    // The rows of `recording.md`, section "Fact identity": FactIdentity.of(fact) computes the identity from a Fact.

    private val jiraS = aSourceRef("jira-its")
    private val originV = aSourceRef("origin-git")
    private val forkW = aSourceRef("fork-git")
    private val shop123 = TestKey(EntityKind.ISSUE, "SHOP-123")
    private val main = TestKey(EntityKind.BRANCH, "main")
    private val status = CanonicalAttribute("status")
    private val pointsAt = CanonicalAttribute("points at")

    private fun reported(statementId: String) = ReportedOrObserved.Reported(ProviderStatementId(statementId))

    private fun inProgress(
        validFrom: String,
        statementId: String,
        run: String,
    ) = aFact(jiraS, shop123, status, Value.Text("In Progress"), Instant.parse(validFrom), reported(statementId), IndexingRunId(run))

    private fun mainPointsAt(
        hash: String,
        validFrom: String,
        run: String,
    ) = aFact(
        originV,
        main,
        pointsAt,
        Value.Reference(TestKey(EntityKind.COMMIT, hash)),
        Instant.parse(validFrom),
        ReportedOrObserved.Observed(),
        IndexingRunId(run)
    )

    @Test
    fun `row 1 - the fact identity of a fact holds the fields 1 to 3 and 5 to 7 and the digest of the value`() {
        val identity = FactIdentity.of(inProgress("2026-11-03T09:12:00Z", "10023", "R7"))
        assertEquals(jiraS, identity.source)
        assertEquals(shop123, identity.entity)
        assertEquals(status, identity.attribute)
        assertEquals(ValueDigest.of(Value.Text("In Progress")), identity.valueDigest)
        assertEquals(Instant.parse("2026-11-03T09:12:00Z"), identity.validFrom)
        assertEquals(FactKind.REPORTED, identity.kind)
        assertEquals(ProviderStatementId("10023"), identity.statementId)
    }

    @Test
    fun `row 2 - a second indexing run that reads the same statement yields the same fact identity`() {
        val first = FactIdentity.of(inProgress("2026-11-03T09:12:00Z", "10023", "R7"))
        val again = FactIdentity.of(inProgress("2026-11-03T09:12:00Z", "10023", "R8"))
        assertEquals(first, again)
        assertEquals(first.hashCode(), again.hashCode())
    }

    @Test
    fun `row 3 - the same value from another point in time and another statement yields another fact identity`() {
        val first = FactIdentity.of(inProgress("2026-11-03T09:12:00Z", "10023", "R7"))
        val later = FactIdentity.of(inProgress("2026-11-12T08:30:00Z", "10040", "R8"))
        assertEquals(first.valueDigest, later.valueDigest)
        assertNotEquals(first, later)
    }

    @Test
    fun `row 4 - two statements that set one value at one point in time yield two fact identities`() {
        val done = Value.Text("Done")
        val automation =
            FactIdentity.of(
                aFact(jiraS, shop123, status, done, Instant.parse("2026-11-25T09:00:00Z"), reported("10050"), IndexingRunId("R9"))
            )
        val alice =
            FactIdentity.of(
                aFact(jiraS, shop123, status, done, Instant.parse("2026-11-25T09:00:00Z"), reported("10051"), IndexingRunId("R9"))
            )
        assertNotEquals(automation, alice)
    }

    @Test
    fun `row 5 - an observed fact has a fact identity without the provider's own id`() {
        val identity = FactIdentity.of(mainPointsAt("abc123", "2026-11-18T10:00:00Z", "R7"))
        assertEquals(FactKind.OBSERVED, identity.kind)
        assertNull(identity.statementId)
        assertEquals(ValueDigest.of(Value.Reference(TestKey(EntityKind.COMMIT, "abc123"))), identity.valueDigest)
    }

    @Test
    fun `a later observation of an unchanged value gets a fact identity of its own - row 6 needs invariant 9`() {
        // Row 6 of `recording.md` appends nothing, but the Fact identity does not prove row 6: `core` derives no
        // Observed fact for the value that the latest Fact holds (invariant 9, issue RUN-3). This test shows why the
        // rule of invariant 9 is needed: the two observations differ only in the point in time.
        val first = FactIdentity.of(mainPointsAt("abc123", "2026-11-18T10:00:00Z", "R7"))
        val unchanged = FactIdentity.of(mainPointsAt("abc123", "2026-11-19T10:00:00Z", "R8"))
        assertNotEquals(first, unchanged)
        assertEquals(
            identity(
                source = first.source,
                entity = first.entity,
                attribute = first.attribute,
                valueDigest = first.valueDigest,
                validFrom = Instant.parse("2026-11-19T10:00:00Z"),
                kind = FactKind.OBSERVED,
                statementId = null,
            ),
            unchanged,
        )
    }

    @Test
    fun `row 7 - an observation of another value yields another value digest`() {
        val first = FactIdentity.of(mainPointsAt("abc123", "2026-11-18T10:00:00Z", "R7"))
        val forcePushed = FactIdentity.of(mainPointsAt("def456", "2026-11-20T10:00:00Z", "R9"))
        assertNotEquals(first.valueDigest, forcePushed.valueDigest)
        assertNotEquals(first, forcePushed)
    }

    @Test
    fun `row 8 - one commit that two sources hold yields two fact identities that differ only in the source`() {
        fun authorEmail(source: SourceRef) =
            FactIdentity.of(
                aFact(
                    source,
                    TestKey(EntityKind.COMMIT, "abc123"),
                    CanonicalAttribute("author email"),
                    Value.Text("alice@example.org"),
                    Instant.parse("2026-11-02T07:00:00.000Z"),
                    reported("abc123"),
                    IndexingRunId("R7"),
                ),
            )
        val origin = authorEmail(originV)
        val fork = authorEmail(forkW)
        assertNotEquals(origin, fork)
        assertEquals(
            identity(
                source = forkW,
                entity = origin.entity,
                attribute = origin.attribute,
                valueDigest = origin.valueDigest,
                validFrom = origin.validFrom,
                statementId = origin.statementId
            ),
            fork
        )
    }

    @Test
    fun `a Fact with the value "" and a Fact with ∅ have different Fact identities`() {
        val empty =
            aFact(
                jiraS,
                shop123,
                CanonicalAttribute("body"),
                Value.Text(""),
                Instant.parse("2026-11-21T09:00:00Z"),
                reported("10060"),
                IndexingRunId("R9")
            )
        val absent =
            aFact(
                jiraS,
                shop123,
                CanonicalAttribute("body"),
                Value.Absent,
                Instant.parse("2026-11-21T09:00:00Z"),
                reported("10060"),
                IndexingRunId("R9")
            )

        assertNotEquals(FactIdentity.of(empty), FactIdentity.of(absent))
    }

    @Test
    fun `the fact identity does not hold whether an observed fact is a baseline fact`() {
        val observed =
            aFact(
                originV,
                main,
                pointsAt,
                Value.Text("x"),
                Instant.parse("2026-11-18T10:00:00Z"),
                ReportedOrObserved.Observed(),
                IndexingRunId("R7")
            )
        val baseline =
            aFact(
                originV,
                main,
                pointsAt,
                Value.Text("x"),
                Instant.parse("2026-11-18T10:00:00Z"),
                ReportedOrObserved.Observed(isBaseline = true),
                IndexingRunId("R7")
            )
        assertEquals(FactIdentity.of(observed), FactIdentity.of(baseline))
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
