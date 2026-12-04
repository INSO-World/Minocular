package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.project.domain

import at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.domain.Commit

// core 8: project depends on the domain area vcs.
data class SourceId(
    val value: String,
    val head: Commit?
)
