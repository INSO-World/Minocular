package at.ac.inso.busy.binocular.core.indexing.application.port.inbound

import at.ac.inso.busy.binocular.core.indexing.domain.TestSourceResult
import at.ac.inso.busy.binocular.core.project.domain.SourceRef

/** Inbound port `TestSource`: `docs/architecture/use-cases.md`, section "Inbound use cases". */
interface TestSource {
    fun test(source: SourceRef): TestSourceResult
}
