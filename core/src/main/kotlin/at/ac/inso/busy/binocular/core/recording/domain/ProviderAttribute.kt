package at.ac.inso.busy.binocular.core.recording.domain

/** A field of an item as one Provider names the field, such as `customfield_10016` of one Jira instance. */
data class ProviderAttribute(
    override val name: String,
    override val member: Member? = null,
) : Attribute {
    init {
        require(name.isNotBlank()) { "name must not be blank" }
    }
}
