package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.domain

import at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.its.domain.Issue
import at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.application.port.inbound.ReadCommits
import java.time.Instant
import java.time.LocalDateTime

// core 1 (depends on application), core 5 (Instant.now()), core 6 (LocalDateTime), core 7 (println),
// core 8 (cycle with its).
data class Commit(
    val hash: String,
    val at: LocalDateTime,
    val fixes: Issue?,
    val port: ReadCommits?
) {
    fun stamp(): Instant {
        println(hash)
        return Instant.now()
    }
}
