package at.ac.inso.busy.binocular.core.indexing.application.usecase

import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.CiSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.ItsSource
import at.ac.inso.busy.binocular.core.indexing.application.port.outbound.VcsSource
import at.ac.inso.busy.binocular.core.indexing.domain.BatchSequence
import at.ac.inso.busy.binocular.core.indexing.domain.CallOutcome
import at.ac.inso.busy.binocular.core.indexing.domain.CallResult
import at.ac.inso.busy.binocular.core.indexing.domain.CiCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.IndexWindow
import at.ac.inso.busy.binocular.core.indexing.domain.ItemBatch
import at.ac.inso.busy.binocular.core.indexing.domain.ItsCheckpoint
import at.ac.inso.busy.binocular.core.indexing.domain.RefHead
import at.ac.inso.busy.binocular.core.indexing.domain.TestSourceResult
import at.ac.inso.busy.binocular.core.indexing.domain.VcsBatch
import at.ac.inso.busy.binocular.core.indexing.domain.VcsCheckpoint
import at.ac.inso.busy.binocular.core.project.application.port.outbound.ProjectCatalog
import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Provider
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/** `TestSourceUseCase`: `use-cases.md`, row "Test a Source's connection" (issue #8). */
class TestSourceUseCaseTest {
    // Each call of a connection test, in the order of the calls: the name of the Source port and the Source that the call tests.
    private val tested = mutableListOf<Pair<String, Source>>()

    // The answer of the connection test of each Source.
    private val answers = mutableMapOf<SourceId, () -> CallResult<Unit>>()

    private val projectId = ProjectId("P")
    private val backendGit = source(projectId, "backend-git", SourceKind.VCS, ProviderInstance.GIT)
    private val webIssues = source(projectId, "web-issues", SourceKind.ITS, ProviderInstance(Provider.GITHUB, "github.com"))
    private val pipelines = source(projectId, "pipelines", SourceKind.CI, ProviderInstance(Provider.GITLAB, "gitlab.com"))

    // A second Project, whose Source id no Source of Project P holds.
    private val shopId = ProjectId("shop")
    private val shopIssues = source(shopId, "shop-issues", SourceKind.ITS, ProviderInstance(Provider.GITLAB, "gitlab.com"))

    private val catalog =
        object : ProjectCatalog {
            override fun projects() =
                listOf(Project(projectId, listOf(backendGit, webIssues, pipelines)), Project(shopId, listOf(shopIssues)))
        }

    private val useCase = TestSourceUseCase(catalog, FakeVcs(), FakeIts(), FakeCi())

    private fun source(
        projectId: ProjectId,
        id: String,
        kind: SourceKind,
        instance: ProviderInstance,
    ) = Source(SourceId(id), projectId, kind, instance, "https://example.org/$id")

    private fun ref(source: Source) = SourceRef(source.projectId, source.id)

    @Test
    fun `a VCS Source whose Provider answers is Reachable, and TestSource calls only the connection test of VcsSource, once`() {
        answers[backendGit.id] = { CallResult.Success(Unit) }

        assertEquals(TestSourceResult.Reachable, useCase.test(ref(backendGit)))
        assertEquals(listOf("VcsSource" to backendGit), tested)
    }

    @Test
    fun `an ITS Source whose Provider answers is Reachable, and TestSource calls only the connection test of ItsSource, once`() {
        answers[webIssues.id] = { CallResult.Success(Unit) }

        assertEquals(TestSourceResult.Reachable, useCase.test(ref(webIssues)))
        assertEquals(listOf("ItsSource" to webIssues), tested)
    }

    @Test
    fun `a CI Source whose Provider answers is Reachable, and TestSource calls only the connection test of CiSource, once`() {
        answers[pipelines.id] = { CallResult.Success(Unit) }

        assertEquals(TestSourceResult.Reachable, useCase.test(ref(pipelines)))
        assertEquals(listOf("CiSource" to pipelines), tested)
    }

    @Test
    fun `Throttled returns Failed with the same point in time, and TestSource calls the Source port once and does not wait`() {
        val throttled = CallOutcome.Throttled(Instant.parse("2026-12-10T14:05:00Z"))
        answers[webIssues.id] = { CallResult.Failure(throttled) }

        val result = useCase.test(ref(webIssues))

        assertEquals(TestSourceResult.Failed(CallOutcome.Throttled(Instant.parse("2026-12-10T14:05:00Z"))), result)
        assertEquals(listOf("ItsSource" to webIssues), tested)
    }

    @Test
    fun `Unauthorized returns Failed with Unauthorized, and TestSource calls the Source port once`() {
        answers[pipelines.id] = { CallResult.Failure(CallOutcome.Unauthorized) }

        assertEquals(TestSourceResult.Failed(CallOutcome.Unauthorized), useCase.test(ref(pipelines)))
        assertEquals(listOf("CiSource" to pipelines), tested)
    }

    @Test
    fun `Unavailable returns Failed with Unavailable, and TestSource calls the Source port once and does not retry`() {
        answers[backendGit.id] = { CallResult.Failure(CallOutcome.Unavailable) }

        assertEquals(TestSourceResult.Failed(CallOutcome.Unavailable), useCase.test(ref(backendGit)))
        assertEquals(listOf("VcsSource" to backendGit), tested)
    }

    @Test
    fun `a Project id that the ProjectCatalog does not hold returns UnknownSource with the SourceRef and calls no Source port`() {
        val unknown = SourceRef(ProjectId("Q"), backendGit.id)

        assertEquals(TestSourceResult.UnknownSource(unknown), useCase.test(unknown))
        assertEquals(emptyList(), tested)
    }

    @Test
    fun `a Source id that the Project does not hold returns UnknownSource with the SourceRef and calls no Source port`() {
        val unknown = SourceRef(projectId, SourceId("frontend-git"))

        assertEquals(TestSourceResult.UnknownSource(unknown), useCase.test(unknown))
        assertEquals(emptyList(), tested)
    }

    @Test
    fun `a Source id that only another Project holds returns UnknownSource with the SourceRef and calls no Source port`() {
        val unknown = SourceRef(projectId, shopIssues.id)

        assertEquals(TestSourceResult.UnknownSource(unknown), useCase.test(unknown))
        assertEquals(emptyList(), tested)
    }

    @Test
    fun `an exception that the Source port throws reaches the caller of TestSource unchanged`() {
        val failure = IllegalStateException("the git process died")
        answers[backendGit.id] = { throw failure }

        val thrown = assertFailsWith<IllegalStateException> { useCase.test(ref(backendGit)) }

        assertSame(failure, thrown)
        assertEquals(listOf("VcsSource" to backendGit), tested)
    }

    /**
     * The proof of the criterion "`TestSource` claims no Project and records nothing" of issue #8. A behaviour test cannot observe a
     * call that never happens to a port the use case does not hold, so this test pins the ports that the use case holds. Only
     * `RunRegistry` claims a Project, writes a run snapshot and renews a Run lease, and only `FactLog` appends a Fact or a Checkpoint.
     * The test also backs "does not wait when the Provider answers Throttled": without a `Clock`, the use case cannot read the time
     * that it would wait for (`core/README.md`, rule 5). The tests of the Call outcomes above prove the one call to the Source port.
     *
     * The test fails on purpose when a change adds any parameter to the constructor. Such a change must first check the new
     * dependency against `use-cases.md`, row "Test a Source's connection", and then update the expected list below.
     */
    @Test
    fun `TestSource receives no RunRegistry and no FactLog, so it claims no Project and records nothing`() {
        val parameters =
            TestSourceUseCase::class.java.constructors
                .single()
                .parameterTypes
                .toList()

        assertEquals(listOf(ProjectCatalog::class.java, VcsSource::class.java, ItsSource::class.java, CiSource::class.java), parameters)
    }

    private fun connectionTest(
        port: String,
        source: Source,
    ): CallResult<Unit> {
        tested += port to source
        return answers.getValue(source.id)()
    }

    private inner class FakeVcs : VcsSource {
        override fun refs(source: Source): CallResult<List<RefHead>> = error(ONLY_THE_CONNECTION_TEST)

        override fun walk(
            source: Source,
            runId: IndexingRunId,
            head: RefHead,
            checkpoint: VcsCheckpoint?,
            window: IndexWindow,
        ): BatchSequence<VcsBatch> = error(ONLY_THE_CONNECTION_TEST)

        override fun testConnection(source: Source) = connectionTest("VcsSource", source)
    }

    private inner class FakeIts : ItsSource {
        override fun read(
            source: Source,
            runId: IndexingRunId,
            checkpoint: ItsCheckpoint?,
            window: IndexWindow,
        ): BatchSequence<ItemBatch> = error(ONLY_THE_CONNECTION_TEST)

        override fun testConnection(source: Source) = connectionTest("ItsSource", source)
    }

    private inner class FakeCi : CiSource {
        override fun read(
            source: Source,
            runId: IndexingRunId,
            checkpoint: CiCheckpoint?,
            window: IndexWindow,
        ): BatchSequence<ItemBatch> = error(ONLY_THE_CONNECTION_TEST)

        override fun testConnection(source: Source) = connectionTest("CiSource", source)
    }

    private companion object {
        const val ONLY_THE_CONNECTION_TEST = "TestSource calls only the connection test of a Source port"
    }
}
