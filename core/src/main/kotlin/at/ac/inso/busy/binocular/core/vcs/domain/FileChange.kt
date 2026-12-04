package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * What one Commit changes in one File (`CONTEXT.md`, File change). `core` computes the diff hunks from the old Blob and
 * the new Blob: `vcs.md`, point 5. Null: no Fact states the value yet (ADR 0008).
 */
data class FileChange(
    override val project: ProjectId,
    override val key: Key,
    val oldPath: String?,
    val newPath: String?,
    val kindOfChange: KindOfChange?,
    val oldBlob: Blob.Key?,
    val newBlob: Blob.Key?,
    /** The rename setting that produced the File change, such as a similarity threshold of 50 %: `vcs.md`, point 3. */
    val renameSetting: String?,
) : Entity<FileChange.Key>() {
    /**
     * The key of a File change: the source Commit, the target Commit and the File of the File change
     * (`domain-model.md`, section "The key of an entity inside its Project", decision of 2026-12-02). The source Commit
     * is the older Commit of the diff and is `null` for a diff against the empty tree, as at a root Commit.
     */
    data class Key(
        val source: Commit.Key?,
        val target: Commit.Key,
        val file: File.Key,
    ) : EntityKey {
        override val kind: EntityKind get() = EntityKind.FILE_CHANGE

        // The empty text stands for the absent source Commit, as the absent host of a Provider instance (ADR 0008).
        override val canonicalParts: List<String>
            get() = (source?.canonicalParts ?: listOf("")) + target.canonicalParts + file.canonicalParts
    }

    /** The kind of change of a File change. */
    enum class KindOfChange { ADDED, MODIFIED, DELETED, RENAMED }
}
