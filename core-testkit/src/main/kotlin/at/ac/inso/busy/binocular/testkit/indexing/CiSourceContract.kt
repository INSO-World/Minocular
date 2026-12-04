package at.ac.inso.busy.binocular.testkit.indexing

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.CiSource

/** Contract suite of the port `CiSource`; each adapter subclasses it. */
abstract class CiSourceContract {
    protected abstract fun ciSource(): CiSource
}
