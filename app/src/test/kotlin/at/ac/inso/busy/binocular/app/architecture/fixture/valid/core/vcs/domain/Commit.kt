package at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.domain

import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.recording.domain.Fact
import java.time.ZoneOffset

data class Commit(
    val hash: String,
    val fact: Fact,
    val authorUtcOffset: ZoneOffset
)

sealed interface ReadCommitsResult {
    data class Read(
        val commits: List<Commit>
    ) : ReadCommitsResult

    data object SourceUnknown : ReadCommitsResult
}
