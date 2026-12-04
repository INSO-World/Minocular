package at.ac.inso.busy.binocular.core.recording.domain

/** The one value of an attribute with several values that the attribute names beside its name. */
sealed interface Member {
    /** A member entity, such as the Label bug in `labelled[Label bug]`. */
    data class Entity(
        val key: EntityKey
    ) : Member

    /** A member text, such as the path in `conflicting file[src/Main.kt]`. */
    data class Text(
        val value: String
    ) : Member {
        init {
            // Not isNotBlank: git allows a path that holds only spaces.
            require(value.isNotEmpty()) { "a member text must not be empty" }
        }
    }
}
