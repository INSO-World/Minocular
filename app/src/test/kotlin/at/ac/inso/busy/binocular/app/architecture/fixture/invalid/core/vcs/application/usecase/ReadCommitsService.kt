package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.application.usecase

import at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.application.port.inbound.ReadCommits

// core 3: the name does not end with UseCase.
class ReadCommitsService : ReadCommits {
    override fun execute(source: String) = source.length

    override fun cancel() = Unit
}
