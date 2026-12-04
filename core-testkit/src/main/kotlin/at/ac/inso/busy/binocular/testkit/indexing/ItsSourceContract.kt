package at.ac.inso.busy.binocular.testkit.indexing

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.ItsSource

/** Contract suite of the port `ItsSource`; each adapter subclasses it. */
abstract class ItsSourceContract {
    protected abstract fun itsSource(): ItsSource
}
