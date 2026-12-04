package at.ac.inso.busy.binocular.testkit.links

import at.ac.inso.busy.binocular.core.links.application.port.outbound.MentionReader

/** Contract suite of the port `MentionReader`; each adapter subclasses it. */
abstract class MentionReaderContract {
    protected abstract fun reader(): MentionReader
}
