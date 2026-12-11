package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/** One path in one VCS Source, such as `src/Main.kt` of the VCS Source `binocular-backend` (`CONTEXT.md`, File). */
data class File(
    override val project: ProjectId,
    override val key: Key,
    /** The Links "renamed to", which `core` derives from the File changes of the kind renamed: `vcs.md`, point 3. */
    val renamedTo: Set<Key>,
) : Entity<File.Key>() {
    /** The key of a File: the Source and the path of the File in that Source. */
    data class Key(
        val sourceId: SourceId,
        val path: String,
    ) : EntityKey {
        init {
            // Not isNotBlank: git allows a path that holds only spaces.
            require(path.isNotEmpty()) { "path must not be empty" }
        }

        override val kind: EntityKind get() = EntityKind.FILE

        override val canonicalParts: List<String> get() = listOf(sourceId.value, path)
    }

    companion object {
        val WEB_URL = CanonicalAttribute("web URL")
    }
}
