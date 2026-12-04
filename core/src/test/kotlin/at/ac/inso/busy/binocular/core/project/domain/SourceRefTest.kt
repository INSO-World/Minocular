package at.ac.inso.busy.binocular.core.project.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SourceRefTest {
    @Test
    fun `the reference keeps its project id and its source id`() {
        val ref = SourceRef(ProjectId("P"), SourceId("backend-git"))
        assertEquals(ProjectId("P"), ref.projectId)
        assertEquals(SourceId("backend-git"), ref.sourceId)
    }

    @Test
    fun `two references of one source in different projects are unequal`() {
        val ref = SourceRef(ProjectId("P"), SourceId("backend-git"))
        assertEquals(SourceRef(ProjectId("P"), SourceId("backend-git")), ref)
        assertNotEquals(SourceRef(ProjectId("Q"), SourceId("backend-git")), ref)
        assertNotEquals(SourceRef(ProjectId("P"), SourceId("frontend-git")), ref)
    }
}
