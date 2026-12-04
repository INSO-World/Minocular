package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.recording.domain

import at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.its.domain.Issue

// core 8: recording depends on the domain area its.
data class Fact(
    val about: Issue
)
