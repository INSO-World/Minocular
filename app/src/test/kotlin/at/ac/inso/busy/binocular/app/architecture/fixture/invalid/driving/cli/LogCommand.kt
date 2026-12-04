package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.driving.cli

import at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.application.usecase.ReadCommitsService

// core 3: a driving adapter depends on a use case class instead of the inbound port.
class LogCommand(
    private val service: ReadCommitsService
) {
    fun run(source: String) = service.execute(source)
}
