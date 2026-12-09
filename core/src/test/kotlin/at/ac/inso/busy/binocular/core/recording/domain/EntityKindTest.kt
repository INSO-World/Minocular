package at.ac.inso.busy.binocular.core.recording.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class EntityKindTest {
    /**
     * The name of an `EntityKind` feeds the iid of every entity of the kind (ADR 0008, decision 4) and the digest of every
     * Reference to such an entity (`recording.md`, section "Encoding a value for its digest"). v1.0 freezes both, so a
     * rename or a removal of a kind must fail the build. A new kind adds its name to this list.
     */
    @Test
    fun `the name of every entity kind is frozen`() {
        assertEquals(
            setOf(
                "COMMIT",
                "ACCOUNT",
                "FILE",
                "FILE_CHANGE",
                "BLOB",
                "BRANCH",
                "TAG",
                "ISSUE",
                "CHANGE_REQUEST",
                "NOTE",
                "PIPELINE_RUN",
                "PIPELINE_JOB",
                "TEST_CASE",
                "TEST_RESULT",
                "QUALITY_ANALYSIS",
                "MILESTONE",
                "SPRINT",
                "LABEL",
                "PROVIDER_EVENT",
                "EXTERNAL_REFERENCE",
            ),
            EntityKind.entries.map { it.name }.toSet(),
        )
    }
}
