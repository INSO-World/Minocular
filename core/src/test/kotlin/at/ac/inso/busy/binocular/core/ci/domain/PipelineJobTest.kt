package at.ac.inso.busy.binocular.core.ci.domain

import at.ac.inso.busy.binocular.core.project.domain.Iid
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CanonicalAttribute
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class PipelineJobTest {
    private fun key(
        source: String = "C",
        providerId: String = "501",
    ) = PipelineJob.Key(SourceId(source), providerId)

    @Test
    fun `the key of the job 501 of the CI source C holds its source and provider id and has the kind pipeline job`() {
        val sourceId = SourceId("C")
        val job = PipelineJob.Key(sourceId, "501")
        assertEquals(sourceId, job.sourceId)
        assertEquals("501", job.providerId)
        assertEquals(EntityKind.PIPELINE_JOB, job.kind)
    }

    @Test
    fun `the same source and the same job id give equal keys with the same hash code`() {
        val job = key()
        val same = key()
        assertEquals(same, job)
        assertEquals(same.hashCode(), job.hashCode())
    }

    @Test
    fun `the same job id in two sources gives two unequal keys`() {
        val job = key()
        val inAnotherSource = key(source = "D")
        assertNotEquals(inAnotherSource, job)
    }

    @Test
    fun `two job ids in one source give two unequal keys`() {
        val job = key()
        val retriedJob = key(providerId = "502")
        assertNotEquals(retriedJob, job)
    }

    @Test
    fun `a blank provider id is rejected`() {
        assertFailsWith<IllegalArgumentException> { key(providerId = "") }
        assertFailsWith<IllegalArgumentException> { key(providerId = " ") }
    }

    @Test
    fun `a provider id that is not blank is accepted`() {
        assertEquals("501", key(providerId = "501").providerId)
    }

    @Test
    fun `a pipeline job key of the same provider id is unequal to a pipeline run key`() {
        assertNotEquals<Any>(key(), PipelineRun.Key(SourceId("C"), "501"))
    }

    @Test
    fun `a pipeline job holds its iid, its key, its values and its pipeline run`() {
        val project = ProjectId("P")
        val run = PipelineRun.Key(SourceId("H"), "9001")
        val job = PipelineJob(project, PipelineJob.Key(SourceId("H"), "3202"), "build", "success", run)
        assertEquals(Iid.of(project), job.iid.project)
        assertEquals("build", job.name)
        assertEquals("success", job.status)
        assertEquals(run, job.partOf)
    }

    @Test
    fun `the constants of LEG-2 name the exact spelling of the missing attributes`() {
        assertEquals(CanonicalAttribute("stage"), PipelineJob.STAGE)
        assertEquals(CanonicalAttribute("created time"), PipelineJob.CREATED_TIME)
        assertEquals(CanonicalAttribute("finished time"), PipelineJob.FINISHED_TIME)
    }
}
