package at.ac.inso.busy.binocular.core.indexing.application.port.inbound

import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ResetCode
import at.ac.inso.busy.binocular.core.indexing.domain.RunMode
import at.ac.inso.busy.binocular.core.indexing.domain.RunStart
import at.ac.inso.busy.binocular.core.indexing.domain.SelectedSourceKinds
import at.ac.inso.busy.binocular.core.project.domain.ProjectId

/** Inbound port `StartIndexingRun`: `docs/architecture/use-cases.md`, section "Inbound use cases". */
interface StartIndexingRun {
    /** Returns after the begin; the Indexing Run goes on (ADR 0007, amendment of 2026-11-30). */
    fun start(
        projectId: ProjectId,
        kinds: SelectedSourceKinds,
        mode: RunMode,
        window: IndexWindow?,
        resetCode: ResetCode?,
    ): RunStart
}
