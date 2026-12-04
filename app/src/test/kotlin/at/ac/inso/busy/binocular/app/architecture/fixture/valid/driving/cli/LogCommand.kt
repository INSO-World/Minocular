package at.ac.inso.busy.binocular.app.architecture.fixture.valid.driving.cli

import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.project.domain.SourceId
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.port.inbound.ReadCommits

class LogCommand(
    private val readCommits: ReadCommits
) {
    fun run(source: String) = readCommits.execute(SourceId(source))
}
