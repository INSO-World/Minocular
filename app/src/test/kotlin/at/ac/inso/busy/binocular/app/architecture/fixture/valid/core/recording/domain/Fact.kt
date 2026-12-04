package at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.recording.domain

import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.project.domain.SourceId
import java.time.Instant

data class Fact(
    val source: SourceId,
    val at: Instant
)
