package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.accounts.domain.Account
import at.ac.inso.busy.binocular.core.ci.domain.PipelineJob
import at.ac.inso.busy.binocular.core.ci.domain.PipelineRun
import at.ac.inso.busy.binocular.core.ci.domain.TestCase
import at.ac.inso.busy.binocular.core.ci.domain.TestResult
import at.ac.inso.busy.binocular.core.its.domain.ChangeRequest
import at.ac.inso.busy.binocular.core.its.domain.Issue
import at.ac.inso.busy.binocular.core.its.domain.Label
import at.ac.inso.busy.binocular.core.its.domain.Milestone
import at.ac.inso.busy.binocular.core.its.domain.Note
import at.ac.inso.busy.binocular.core.its.domain.ProviderEvent
import at.ac.inso.busy.binocular.core.its.domain.Sprint
import at.ac.inso.busy.binocular.core.links.domain.ExternalReference
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.qa.domain.QualityAnalysis
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.Branch
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.File
import at.ac.inso.busy.binocular.core.vcs.domain.FileChange
import at.ac.inso.busy.binocular.core.vcs.domain.Tag
import kotlin.test.Test
import kotlin.test.assertEquals

class EntityKeyTest {
    private val s = SourceId("S")

    /** The parts feed the iid, so a changed part changes the iid of every entity of the kind: ADR 0008, decision 4. */
    @Test
    fun `the parts of every key are its fields in their order`() {
        val run = PipelineRun.Key(s, "77012")
        val case = TestCase.Key(s, "unit", "LoginTest", "rejectsBadPassword")
        val parts =
            mapOf<EntityKey, List<String>>(
                Account.Key.git("Alice", "alice@example.org") to listOf("GIT", "", "alice@example.org"),
                Commit.Key("abc123") to listOf("abc123"),
                File.Key(s, "src/Main.kt") to listOf("S", "src/Main.kt"),
                FileChange.Key(Commit.Key("c1"), Commit.Key("c2"), File.Key(s, "src/Main.kt")) to listOf("c1", "c2", "S", "src/Main.kt"),
                Blob.Key("9f2e41") to listOf("9f2e41"),
                Branch.Key(s, "main") to listOf("S", "main"),
                Tag.Key(s, "v1") to listOf("S", "v1"),
                Issue.Key(s, "#12") to listOf("S", "#12"),
                ChangeRequest.Key(s, "!214") to listOf("S", "!214"),
                Note.Key(s, "9001") to listOf("S", "9001"),
                run to listOf("S", "77012"),
                PipelineJob.Key(s, "501") to listOf("S", "501"),
                case to listOf("S", "unit", "LoginTest", "rejectsBadPassword"),
                TestResult.Key(run, case) to listOf("S", "77012", "S", "unit", "LoginTest", "rejectsBadPassword"),
                QualityAnalysis.Key(s, "AX-1") to listOf("S", "AX-1"),
                Milestone.Key(s, "311") to listOf("S", "311"),
                Sprint.Key(s, "4711") to listOf("S", "4711"),
                Label.Key(s, "bug") to listOf("S", "bug"),
                ProviderEvent.Key(s, "10023") to listOf("S", "10023"),
                ExternalReference.Key("https://example.org/1") to listOf("https://example.org/1"),
            )
        assertEquals(EntityKind.entries.toSet(), parts.keys.map { it.kind }.toSet())
        assertEquals(parts.values.toList(), parts.keys.map { it.canonicalParts })
    }
}
