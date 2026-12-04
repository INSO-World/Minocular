package at.ac.inso.busy.binocular.testkit.vcs

import at.ac.inso.busy.binocular.core.vcs.application.port.outbound.DiffEngine

/** Contract suite of the port `DiffEngine`; each adapter subclasses it. */
abstract class DiffEngineContract {
    protected abstract fun engine(): DiffEngine
}
