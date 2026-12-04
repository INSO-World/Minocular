package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.application.port.inbound

// core 3: an inbound port with two public methods.
interface ReadCommits {
    fun execute(source: String): Int

    fun cancel()
}
