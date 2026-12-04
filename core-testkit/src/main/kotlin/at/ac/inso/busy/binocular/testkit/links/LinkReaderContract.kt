package at.ac.inso.busy.binocular.testkit.links

import at.ac.inso.busy.binocular.core.links.application.port.outbound.LinkReader

/** Contract suite of the port `LinkReader`; each adapter subclasses it. */
abstract class LinkReaderContract {
    protected abstract fun reader(): LinkReader
}
