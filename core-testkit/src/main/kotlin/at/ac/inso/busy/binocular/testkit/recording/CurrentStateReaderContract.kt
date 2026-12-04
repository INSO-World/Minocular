package at.ac.inso.busy.binocular.testkit.recording

import at.ac.inso.busy.binocular.core.recording.application.port.outbound.CurrentStateReader

/** Contract suite of the port `CurrentStateReader`; each adapter subclasses it. */
abstract class CurrentStateReaderContract {
    protected abstract fun reader(): CurrentStateReader
}
