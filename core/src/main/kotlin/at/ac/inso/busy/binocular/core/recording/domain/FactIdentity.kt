package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The seven fields that make two Facts the same Fact: the Indexing Run is lineage and not part of the identity.
 */
class FactIdentity(
    val source: SourceRef,
    val entity: EntityKey,
    val attribute: Attribute,
    val valueDigest: ValueDigest,
    validFrom: Instant,
    val kind: FactKind,
    val statementId: ProviderStatementId?,
) {
    val validFrom: Instant = validFrom.truncatedTo(ChronoUnit.MILLIS)

    init {
        require((kind == FactKind.REPORTED) == (statementId != null)) {
            "a Reported fact carries the Provider's own id of the statement and an Observed fact carries none"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is FactIdentity && fields() == other.fields()
    }

    override fun hashCode(): Int = fields().hashCode()

    override fun toString(): String =
        "FactIdentity(source=$source, entity=$entity, attribute=$attribute, valueDigest=$valueDigest, " +
            "validFrom=$validFrom, kind=$kind, statementId=$statementId)"

    private fun fields() = listOf(source, entity, attribute, valueDigest, validFrom, kind, statementId)

    companion object {
        /**
         * The Fact identity of the Fact: the fields 1 to 3 and 5 to 7 of the Fact and the digest of its value
         * (`recording.md`, section "Fact identity"). The Indexing Run is lineage, and whether an Observed fact is a
         * Baseline fact is not part of the Fact identity (`recording.md`, section "The fields of a Fact").
         */
        fun of(fact: Fact): FactIdentity =
            FactIdentity(
                source = fact.source,
                entity = fact.entity,
                attribute = fact.attribute,
                valueDigest = ValueDigest.of(fact.value),
                validFrom = fact.validFrom,
                kind = fact.reportedOrObserved.kind,
                statementId =
                    when (val reportedOrObserved = fact.reportedOrObserved) {
                        is ReportedOrObserved.Reported -> reportedOrObserved.statementId
                        is ReportedOrObserved.Observed -> null
                    },
            )
    }
}
