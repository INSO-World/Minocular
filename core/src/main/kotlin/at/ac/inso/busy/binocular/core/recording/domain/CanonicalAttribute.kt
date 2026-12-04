package at.ac.inso.busy.binocular.core.recording.domain

/** An attribute that the domain model names and defines for one kind of entity, such as the status of an Issue. */
data class CanonicalAttribute(
    override val name: String,
    override val member: Member? = null,
) : Attribute {
    init {
        require(name.isNotBlank()) { "name must not be blank" }
    }
}
