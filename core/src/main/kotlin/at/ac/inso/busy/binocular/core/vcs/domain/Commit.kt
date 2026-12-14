package at.ac.inso.busy.binocular.core.vcs.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.Entity
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import java.time.Instant
import java.time.ZoneOffset

/**
 * An immutable snapshot of a repository's contents with its author, message and parent Commits (`CONTEXT.md`, Commit).
 * The Commit keeps its git author as written: `accounts.md`, point 2. Null: no Fact states the value yet (ADR 0008).
 */
data class Commit(
    override val project: ProjectId,
    override val key: Key,
    val message: String?,
    val authorName: String?,
    val authorEmail: String?,
    val authorDate: Instant?,
    val authorUtcOffset: ZoneOffset?,
    val committerName: String?,
    val committerEmail: String?,
    val committerDate: Instant?,
    val committerUtcOffset: ZoneOffset?,
    /**
     * The parent Commits in the order that git states them. Empty for a root Commit, and for a Commit whose parents no
     * Fact states: `vcs.md`, section "A Commit that no VCS Source holds".
     */
    val parents: List<Key>,
    /** The Link "authored by", which `core` derives by the Author matching strategy. */
    val author: Account.Key?,
) : Entity<Commit.Key>() {
    init {
        requireMillis(authorDate, committerDate)
    }

    /** The key of a Commit: the hash that git computes from the Commit. */
    @JvmInline
    value class Key private constructor(
        val hash: String,
    ) : EntityKey {
        override val kind: EntityKind get() = EntityKind.COMMIT

        override val canonicalParts: List<String> get() = listOf(hash)

        companion object {
            operator fun invoke(hash: String): Key = Key(gitHash(hash))
        }
    }

    companion object {
        val WEB_URL = CanonicalAttribute("web URL")
    }
}
