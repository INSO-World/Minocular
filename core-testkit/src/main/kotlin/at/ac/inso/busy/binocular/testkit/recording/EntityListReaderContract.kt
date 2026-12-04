package at.ac.inso.busy.binocular.testkit.recording

import at.ac.inso.busy.binocular.core.recording.application.port.outbound.EntityListReader

/** Contract suite of the port `EntityListReader`; each adapter subclasses it. */
abstract class EntityListReaderContract {
    protected abstract fun reader(): EntityListReader
}
