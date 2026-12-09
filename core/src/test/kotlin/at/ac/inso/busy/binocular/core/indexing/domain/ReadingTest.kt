package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.Provider
import at.ac.inso.busy.binocular.core.project.domain.ProviderInstance
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.recording.domain.ProviderStatementId
import at.ac.inso.busy.binocular.core.recording.domain.ReportedOrObserved
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import at.ac.inso.busy.binocular.core.recording.domain.Value
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** `indexing.md`, section "Reading the Sources", rules 1 and 2. */
class StartOrderTest {
    private val projectId = ProjectId("P")

    private fun source(
        id: String,
        kind: SourceKind,
    ) = Source(SourceId(id), projectId, kind, ProviderInstance(Provider.GITHUB, "github.com"), "https://github.com/org/$id")

    private val webIssues = source("web-issues", SourceKind.ITS)
    private val backendGit = source("backend-git", SourceKind.VCS)
    private val pipelines = source("pipelines", SourceKind.CI)
    private val appIssues = source("app-issues", SourceKind.ITS)

    // The Project configuration lists the Sources in an order that is neither the start order nor the order of the Source ids.
    private val project = Project(projectId, listOf(webIssues, backendGit, pipelines, appIssues))

    private val allKinds = SelectedSourceKinds(setOf(SourceKind.VCS, SourceKind.ITS, SourceKind.CI))

    @Test
    fun `the kinds start in the order VCS, ITS, CI, and the Sources of a kind in the order of their Source ids`() {
        assertEquals(
            listOf(
                KindSources(SourceKind.VCS, listOf(backendGit)),
                KindSources(SourceKind.ITS, listOf(appIssues, webIssues)),
                KindSources(SourceKind.CI, listOf(pipelines)),
            ),
            startOrder(project, allKinds),
        )
    }

    @Test
    fun `the order holds only the selected kinds`() {
        assertEquals(
            listOf(KindSources(SourceKind.ITS, listOf(appIssues, webIssues)), KindSources(SourceKind.CI, listOf(pipelines))),
            startOrder(project, SelectedSourceKinds(setOf(SourceKind.CI, SourceKind.ITS))),
        )
    }

    @Test
    fun `a selected kind without a Source of the Project keeps its place in the order, with no Source`() {
        val ciOnly = Project(projectId, listOf(pipelines))
        assertEquals(
            listOf(
                KindSources(SourceKind.VCS, emptyList()),
                KindSources(SourceKind.ITS, emptyList()),
                KindSources(SourceKind.CI, listOf(pipelines)),
            ),
            startOrder(ciOnly, SelectedSourceKinds(setOf(SourceKind.CI, SourceKind.VCS, SourceKind.ITS))),
        )
    }

    @Test
    fun `the Source ids compare as text, character by character, so an upper-case letter comes before a lower-case letter`() {
        val upper = source("Web-issues", SourceKind.ITS)
        assertEquals(
            listOf(KindSources(SourceKind.ITS, listOf(upper, appIssues))),
            startOrder(Project(projectId, listOf(appIssues, upper)), SelectedSourceKinds(setOf(SourceKind.ITS))),
        )
    }
}

/** `indexing.md`, section "Reading the Sources", rule 3. */
class CountItemsTest {
    private val source = SourceRef(ProjectId("P"), SourceId("backend-git"))

    private fun fact(entity: EntityKey) =
        Fact(
            source,
            entity,
            CanonicalAttribute("title"),
            Value.Text("x"),
            Instant.parse("2026-11-03T09:12:00Z"),
            ReportedOrObserved.Reported(ProviderStatementId("1")),
            IndexingRunId("R7"),
        )

    private val commitA = Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")
    private val commitB = Commit.Key("9fceb02d0ae598e95dc970b74767f19372d61af8")
    private val commitC = Commit.Key("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391")

    @Test
    fun `a VCS batch counts each Commit of its Facts once and each Commit stub`() {
        val facts =
            listOf(
                fact(commitA),
                fact(commitA),
                fact(commitB),
                fact(TestKey(EntityKind.FILE_CHANGE, "a.kt")),
                fact(TestKey(EntityKind.FILE, "a.kt"))
            )
        assertEquals(3, countItems(SourceKind.VCS, facts, listOf(CommitStub(commitC, emptyList()))))
    }

    @Test
    fun `a Commit with Facts and a Commit stub counts once`() {
        assertEquals(1, countItems(SourceKind.VCS, listOf(fact(commitA)), listOf(CommitStub(commitA, emptyList()))))
    }

    @Test
    fun `an ITS batch counts its Issues and Change Requests, and no other entity`() {
        val facts =
            listOf(
                fact(TestKey(EntityKind.ISSUE, "#12")),
                fact(TestKey(EntityKind.ISSUE, "#12")),
                fact(TestKey(EntityKind.CHANGE_REQUEST, "!4")),
                fact(TestKey(EntityKind.NOTE, "n1")),
                fact(TestKey(EntityKind.ACCOUNT, "bob")),
                fact(commitA),
            )
        assertEquals(2, countItems(SourceKind.ITS, facts))
    }

    @Test
    fun `a CI batch counts its Pipeline Runs, and no other entity`() {
        val facts =
            listOf(
                fact(TestKey(EntityKind.PIPELINE_RUN, "101")),
                fact(TestKey(EntityKind.PIPELINE_RUN, "102")),
                fact(TestKey(EntityKind.PIPELINE_JOB, "101-1")),
                fact(TestKey(EntityKind.ISSUE, "#12")),
            )
        assertEquals(2, countItems(SourceKind.CI, facts))
    }

    @Test
    fun `a batch without an item counts none`() {
        assertEquals(0, countItems(SourceKind.ITS, emptyList()))
        assertEquals(0, countItems(SourceKind.VCS, listOf(fact(TestKey(EntityKind.BRANCH, "main")))))
    }
}
