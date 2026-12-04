package at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.application.port.outbound

import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.project.domain.SourceId
import at.ac.inso.busy.binocular.app.architecture.fixture.valid.core.vcs.domain.Commit

interface CommitReader {
    fun read(source: SourceId): List<Commit>?

    // core 2: Unit is a type of the root package kotlin.
    fun probe(source: SourceId): List<Unit>
}
