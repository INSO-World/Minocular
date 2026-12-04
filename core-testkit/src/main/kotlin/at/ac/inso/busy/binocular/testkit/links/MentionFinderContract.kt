package at.ac.inso.busy.binocular.testkit.links

import at.ac.inso.busy.binocular.core.links.application.port.outbound.MentionFinder

/** Contract suite of the port `MentionFinder`; each adapter subclasses it. */
abstract class MentionFinderContract {
    protected abstract fun finder(): MentionFinder
}
