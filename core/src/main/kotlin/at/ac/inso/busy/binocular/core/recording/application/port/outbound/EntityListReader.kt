package at.ac.inso.busy.binocular.core.recording.application.port.outbound

import at.ac.inso.busy.binocular.core.recording.domain.KeyPage
import at.ac.inso.busy.binocular.core.recording.domain.ListQuery

/** Keys of the entities of one kind, page by page: section "Lists" of `docs/architecture/ports.md`. */
interface EntityListReader {
    fun page(query: ListQuery): KeyPage
}
