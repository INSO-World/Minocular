package at.ac.inso.busy.binocular.core.recording.domain

/**
 * The key of an entity inside its Project. An implementation is the nested type `Key` of the class of its entity, such as
 * `Commit.Key`: an inline value class or a data class, so equal keys are equal (ADR 0008, decision 3).
 */
interface EntityKey {
    val kind: EntityKind

    /**
     * The fields of the key as text, in the order of the fields, that feed the iid of the entity: ADR 0008, decision 4.
     * A change of the parts, or of the name of the [EntityKind], changes the iid of every entity of the kind and the
     * value digest of every Reference to such an entity (`recording.md`, section "Encoding a value for its digest").
     */
    val canonicalParts: List<String>
}
