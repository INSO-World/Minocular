package at.ac.inso.busy.binocular.testkit.indexing

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.VcsSource

/** Contract suite of the port `VcsSource`; each adapter subclasses it. */
abstract class VcsSourceContract {
    protected abstract fun vcsSource(): VcsSource
}
