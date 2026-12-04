package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.its.domain

import at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.domain.Commit

// core 8: its and vcs depend on each other.
data class Issue(
    val key: String,
    val fixedBy: Commit?
)
