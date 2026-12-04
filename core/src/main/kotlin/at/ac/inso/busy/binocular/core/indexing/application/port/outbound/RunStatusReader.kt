package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.RunEnd
import at.ac.inso.busy.binocular.core.indexing.domain.RunSnapshot
import at.ac.inso.busy.binocular.core.indexing.domain.SourceState
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceRef

/** Run snapshot, Index window and Source state: row "read ports" of `docs/architecture/ports.md`. */
interface RunStatusReader {
    fun snapshots(projectIds: Set<ProjectId>): Map<ProjectId, RunSnapshot>

    fun indexWindows(projectIds: Set<ProjectId>): Map<ProjectId, IndexWindow>

    fun sourceStates(sources: Set<SourceRef>): Map<SourceRef, SourceState>

    /** The end of the latest ended Indexing Run that selected the kind of the Source; no entry without such a run. */
    fun lastRunEnds(sources: Set<SourceRef>): Map<SourceRef, RunEnd>
}
