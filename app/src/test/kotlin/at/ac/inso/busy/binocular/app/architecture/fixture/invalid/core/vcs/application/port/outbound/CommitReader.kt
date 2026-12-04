package at.ac.inso.busy.binocular.app.architecture.fixture.invalid.core.vcs.application.port.outbound

// core 2: a class in a port package, and a port signature with a type outside domain.
class CommitReaderImpl

interface CommitReader {
    fun read(): CommitReaderImpl

    // core 2: ADR 0007 bans kotlin.Result; the compiler writes a bare Result into the signature as java.lang.Object.
    fun result(): Result<Unit>

    fun results(): List<Result<Unit>>

    fun pair(): Pair<String, String>
}
