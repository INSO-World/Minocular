package at.ac.inso.busy.binocular.testkit.indexing

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.FactLog

/** Contract suite of the port `FactLog`; each adapter subclasses it. */
abstract class FactLogContract {
    protected abstract fun factLog(): FactLog
}
