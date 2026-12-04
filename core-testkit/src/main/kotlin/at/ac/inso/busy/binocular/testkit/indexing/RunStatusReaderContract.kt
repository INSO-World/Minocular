package at.ac.inso.busy.binocular.testkit.indexing

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.RunStatusReader

/** Contract suite of the port `RunStatusReader`; each adapter subclasses it. */
abstract class RunStatusReaderContract {
    protected abstract fun reader(): RunStatusReader
}
