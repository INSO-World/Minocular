package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind

/**
 * A named, movable pointer to a Commit: a Branch or a Tag (`CONTEXT.md`, Ref). git allows a Branch and a Tag of one
 * name in one Source, such as `v1`, so a Branch and a Tag are two kinds of entity.
 */
sealed class Ref : Entity<Ref.Key>() {
    /** The Commit that the latest Observed fact of the Ref points at; null while no Fact states the Commit. */
    abstract val pointsAt: Commit.Key?

    /** The key of a Branch or of a Tag: the Source and the name. */
    sealed interface Key : EntityKey {
        val sourceId: SourceId
        val name: String
        override val canonicalParts: List<String> get() = listOf(sourceId.value, name)
    }
}

/** A Ref below `refs/heads/` of git (`CONTEXT.md`, Branch). */
data class Branch(
    override val project: ProjectId,
    override val key: Branch.Key,
    override val pointsAt: Commit.Key?,
) : Ref() {
    /** The key of a Branch: the Source and the name without `refs/heads/`, such as `main`. */
    data class Key(
        override val sourceId: SourceId,
        override val name: String,
    ) : Ref.Key {
        init {
            require(name.isNotBlank()) { "name must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.BRANCH
    }
}

/** A Ref below `refs/tags/` of git (`CONTEXT.md`, Tag). */
data class Tag(
    override val project: ProjectId,
    override val key: Tag.Key,
    override val pointsAt: Commit.Key?,
) : Ref() {
    /** The key of a Tag: the Source and the name without `refs/tags/`, such as `v1`. */
    data class Key(
        override val sourceId: SourceId,
        override val name: String,
    ) : Ref.Key {
        init {
            require(name.isNotBlank()) { "name must not be blank" }
        }

        override val kind: EntityKind get() = EntityKind.TAG
    }
}
