package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class PipelineRunTest {
    private fun key(
        source: String = "C",
        providerId: String = "77012",
    ) = PipelineRun.Key(SourceId(source), providerId)

    @Test
    fun `the key of the pipeline run 77012 of the CI source C holds its source and provider id and has the kind pipeline run`() {
        val sourceId = SourceId("C")
        val run = PipelineRun.Key(sourceId, "77012")
        assertEquals(sourceId, run.sourceId)
        assertEquals("77012", run.providerId)
        assertEquals(EntityKind.PIPELINE_RUN, run.kind)
    }

    @Test
    fun `the same source and the same pipeline id give equal keys with the same hash code`() {
        val run = key()
        val same = key()
        assertEquals(same, run)
        assertEquals(same.hashCode(), run.hashCode())
    }

    @Test
    fun `the same pipeline id in two sources gives two unequal keys`() {
        val run = key()
        val inAnotherSource = key(source = "D")
        assertNotEquals(inAnotherSource, run)
    }

    @Test
    fun `two pipeline ids in one source give two unequal keys`() {
        val run = key()
        val anotherPipeline = key(providerId = "77013")
        assertNotEquals(anotherPipeline, run)
    }

    @Test
    fun `a blank provider id is rejected`() {
        assertFailsWith<IllegalArgumentException> { key(providerId = "") }
        assertFailsWith<IllegalArgumentException> { key(providerId = " ") }
    }

    @Test
    fun `a provider id that is not blank is accepted`() {
        assertEquals("77012", key(providerId = "77012").providerId)
    }

    @Test
    fun `a pipeline run holds its iid, its key, its status and its commit`() {
        val project = ProjectId("P")
        val run = PipelineRun(project, key(), "failed", true, Commit.Key("abc123"))
        assertEquals(Iid.of(project), run.iid.project)
        assertEquals(key(), run.key)
        assertEquals("failed", run.status)
        assertEquals(true, run.present)
        assertEquals(Commit.Key("abc123"), run.runsFor)
    }

    @Test
    fun `the constants of LEG-2 name the exact spelling of the missing attributes`() {
        assertEquals(CanonicalAttribute("created time"), PipelineRun.CREATED_TIME)
        assertEquals(CanonicalAttribute("updated time"), PipelineRun.UPDATED_TIME)
        assertEquals(CanonicalAttribute("started time"), PipelineRun.STARTED_TIME)
        assertEquals(CanonicalAttribute("finished time"), PipelineRun.FINISHED_TIME)
        assertEquals(CanonicalAttribute("committed time"), PipelineRun.COMMITTED_TIME)
        assertEquals(CanonicalAttribute("duration"), PipelineRun.DURATION)
    }
}
