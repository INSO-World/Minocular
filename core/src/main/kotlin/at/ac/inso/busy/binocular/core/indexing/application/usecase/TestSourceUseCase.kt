package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.inbound.TestSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.CiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.ItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.VcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.TestSourceResult
import at.ac.inso.busy.binocular.core.project.application.port.outbound.ProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.SourceRef

/**
 * Tests the connection of one Source: `use-cases.md`, row "Test a Source's connection". The use case calls the connection test of
 * the Source port of the Source kind once and returns the answer. It does not wait when the Provider answers Throttled and does not
 * call again when the Provider answers Unavailable, because the reactions of `indexing.md`, section "Reaction to a Call outcome",
 * belong to an Indexing Run (ADR 0007, amendment of 2026-12-10). The use case receives no `RunRegistry` and no `FactLog`, so it
 * claims no Project and records nothing. It catches no exception (ADR 0007, row 3).
 */
class TestSourceUseCase(
    private val projects: ProjectCatalog,
    private val vcsSource: VcsSource,
    private val itsSource: ItsSource,
    private val ciSource: CiSource,
) : TestSource {
    override fun test(source: SourceRef): TestSourceResult {
        // A Source id that only another Project holds is unknown, because the use case looks for the Source id in one Project only.
        val found =
            projects
                .projects()
                .find { it.id == source.projectId }
                ?.sources
                ?.find { it.id == source.sourceId }
                ?: return TestSourceResult.UnknownSource(source)
        val answer =
            when (found.kind) {
                SourceKind.VCS -> vcsSource.testConnection(found)
                SourceKind.ITS -> itsSource.testConnection(found)
                SourceKind.CI -> ciSource.testConnection(found)
            }
        return when (answer) {
            is CallResult.Success -> TestSourceResult.Reachable
            is CallResult.Failure -> TestSourceResult.Failed(answer.outcome)
        }
    }
}
