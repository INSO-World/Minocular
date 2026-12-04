package at.ac.inso.busy.binocular.core.links.application.port.outbound

import at.ac.inso.busy.binocular.core.links.domain.Mention
import at.ac.inso.busy.binocular.core.project.domain.Source

/** Mentions in one stored text, in the syntax of one Provider: row `MentionFinder` of `docs/architecture/ports.md`. */
interface MentionFinder {
    fun mentions(
        itsSource: Source,
        text: String,
    ): List<Mention>
}
