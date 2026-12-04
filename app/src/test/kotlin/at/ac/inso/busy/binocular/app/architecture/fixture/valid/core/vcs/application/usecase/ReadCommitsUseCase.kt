package at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.usecase

import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.project.domain.SourceId
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.port.inbound.ReadCommits
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.port.outbound.CommitReader
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.domain.ReadCommitsResult
import java.time.Clock
import java.time.Instant

class ReadCommitsUseCase(
    private val reader: CommitReader,
    private val clock: Clock
) : ReadCommits {
    override fun execute(source: SourceId): ReadCommitsResult {
        check(Instant.now(clock).isAfter(Instant.EPOCH))
        return reader.read(source)?.let { ReadCommitsResult.Read(it) } ?: ReadCommitsResult.SourceUnknown
    }
}
