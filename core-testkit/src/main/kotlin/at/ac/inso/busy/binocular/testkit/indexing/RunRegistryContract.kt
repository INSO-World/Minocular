package at.ac.inso.busy.binocular.testkit.indexing

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.RunRegistry

/** Contract suite of the port `RunRegistry`; each adapter subclasses it. */
abstract class RunRegistryContract {
    protected abstract fun runRegistry(): RunRegistry
}
