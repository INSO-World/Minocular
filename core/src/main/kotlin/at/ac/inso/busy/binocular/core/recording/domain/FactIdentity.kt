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
}
