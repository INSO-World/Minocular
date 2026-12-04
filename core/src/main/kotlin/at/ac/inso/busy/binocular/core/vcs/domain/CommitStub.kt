package at.ac.inso.busy.binocular.core.vcs.domain

/** The hash and the parent Commits of a Commit outside the Index window: invariant 17 of `indexing.md`. */
data class CommitStub(
    val commit: Commit.Key,
    val parents: List<Commit.Key>,
)
