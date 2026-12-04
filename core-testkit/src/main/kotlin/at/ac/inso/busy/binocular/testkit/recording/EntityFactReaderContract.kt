package at.ac.inso.busy.binocular.testkit.recording

import at.ac.inso.busy.binocular.core.recording.application.port.outbound.EntityFactReader

/** Contract suite of the port `EntityFactReader`; each adapter subclasses it. */
abstract class EntityFactReaderContract {
    protected abstract fun reader(): EntityFactReader
}
