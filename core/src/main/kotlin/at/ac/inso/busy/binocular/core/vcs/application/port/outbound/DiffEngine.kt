package at.ac.inso.busy.binocular.core.vcs.application.port.outbound

import at.ac.inso.busy.binocular.core.vcs.domain.DiffAlgorithm
import at.ac.inso.busy.binocular.core.vcs.domain.DiffHunk

/** Diff hunks of an old and a new Blob content: row `DiffEngine` of `docs/architecture/ports.md`. */
interface DiffEngine {
    fun diffHunks(
        oldContent: ByteArray,
        newContent: ByteArray,
        algorithm: DiffAlgorithm
    ): List<DiffHunk>
}
