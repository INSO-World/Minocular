package at.ac.inso.busy.binocular.core.recording.domain

/**
 * A Canonical attribute or a Provider attribute of an entity.
 * `member` is set for an attribute with several values, such as `labelled[Label bug]`.
 */
sealed interface Attribute {
    val name: String

    val member: Member?
}
