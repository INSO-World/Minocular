package at.ac.inso.busy.binocular.core.recording.domain

/** The one concrete `EntityKey` of the tests of this domain area. */
data class TestKey(
    override val kind: EntityKind,
    val value: String,
) : EntityKey {
    override val canonicalParts: List<String> get() = listOf(value)
}
