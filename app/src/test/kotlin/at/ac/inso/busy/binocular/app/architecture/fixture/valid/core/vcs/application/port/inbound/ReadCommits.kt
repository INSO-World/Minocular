package at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.port.inbound

import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.project.domain.SourceId
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.domain.ReadCommitsResult

fun interface ReadCommits {
    fun execute(source: SourceId): ReadCommitsResult
}
