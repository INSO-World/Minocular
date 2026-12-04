package at.ac.inso.busy.binocular.app.architecture.fixture.valid.app

import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.port.inbound.ReadCommits
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.port.outbound.CommitReader
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.usecase.ReadCommitsUseCase
import java.time.Clock

object Wiring {
    fun readCommits(
        reader: CommitReader,
        clock: Clock
    ): ReadCommits = ReadCommitsUseCase(reader, clock)
}
