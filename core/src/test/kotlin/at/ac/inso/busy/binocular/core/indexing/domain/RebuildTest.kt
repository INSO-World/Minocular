package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.links.domain.CanonicalLinkType
import at.ac.inso.busy.binocular.core.links.domain.Link
import at.ac.inso.busy.binocular.core.links.domain.LinkOrigin
import at.ac.inso.busy.binocular.core.links.domain.LinkTarget
import at.ac.inso.busy.binocular.core.links.domain.Mention
import at.ac.inso.busy.binocular.core.links.domain.MentionTarget
import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.recording.domain.CurrentState
import at.ac.inso.busy.binocular.core.recording.domain.EntityKey
import at.ac.inso.busy.binocular.core.recording.domain.IndexingRunId
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class RebuildIdTest {
    @Test
    fun `a rebuild id holds its value`() {
        assertEquals("B1", RebuildId("B1").value)
    }

    @Test
    fun `two rebuild ids of one value are equal with the same hash code`() {
        assertEquals(RebuildId("B1"), RebuildId("B1"))
        assertEquals(RebuildId("B1").hashCode(), RebuildId("B1").hashCode())
    }

    @Test
    fun `two rebuild ids of other values are unequal`() {
        val id = RebuildId("B1")
        assertNotEquals(RebuildId("B2"), id)
        assertNotEquals<Any>(id, "B1")
    }

    @Test
    fun `a blank rebuild id is rejected`() {
        assertFailsWith<IllegalArgumentException> { RebuildId("") }
        assertFailsWith<IllegalArgumentException> { RebuildId(" ") }
    }
}

class RebuildEndTest {
    @Test
    fun `a failed rebuild states its reason`() {
        assertEquals("the disk is full", RebuildEnd.Failed("the disk is full").reason)
        assertFailsWith<IllegalArgumentException> { RebuildEnd.Failed(" ") }
    }
}

class RebuildProgressTest {
    @Test
    fun `a rebuild progress holds its state, its count and its total`() {
        val progress = RebuildProgress(RebuildState.REBUILDING, 7, 21)
        assertEquals(RebuildState.REBUILDING, progress.state)
        assertEquals(7L, progress.recomputed)
        assertEquals(21L, progress.total)
    }

    @Test
    fun `a rebuild that has not counted its entities has no total`() {
        val progress = RebuildProgress(RebuildState.WAITING, 0, null)
        assertEquals(RebuildState.WAITING, progress.state)
        assertEquals(0L, progress.recomputed)
        assertNull(progress.total)
    }

    @Test
    fun `a rebuild that is done has recomputed every entity`() {
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.DONE, 7, null) }
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.DONE, 10, 100) }
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.DONE, 0, null) }
    }

    @Test
    fun `a rebuild recomputes only entities that it has counted`() {
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.REBUILDING, 500, 100) }
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.REBUILDING, 50, null) }
        assertEquals(100L, RebuildProgress(RebuildState.REBUILDING, 100, 100).recomputed)
        assertEquals(0L, RebuildProgress(RebuildState.REBUILDING, 0, null).recomputed)
    }

    @Test
    fun `a rebuild that waits has recomputed no entity`() {
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.WAITING, 1, 100) }
        assertEquals(100L, RebuildProgress(RebuildState.WAITING, 0, 100).total)
    }

    @Test
    fun `no entity recomputed is accepted and a negative number is rejected`() {
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.WAITING, -1, null) }
    }

    @Test
    fun `a total of no entity is accepted and a negative total is rejected`() {
        assertEquals(0L, RebuildProgress(RebuildState.DONE, 0, 0).total)
        assertFailsWith<IllegalArgumentException> { RebuildProgress(RebuildState.REBUILDING, 1, -1) }
    }

    @Test
    fun `two rebuild progresses of the same properties are equal with the same hash code`() {
        assertEquals(RebuildProgress(RebuildState.REBUILDING, 7, 21), RebuildProgress(RebuildState.REBUILDING, 7, 21))
        assertEquals(RebuildProgress(RebuildState.DONE, 7, 7).hashCode(), RebuildProgress(RebuildState.DONE, 7, 7).hashCode())
    }

    @Test
    fun `a rebuild progress that differs in one property is unequal`() {
        val progress = RebuildProgress(RebuildState.REBUILDING, 7, 21)
        val differsInOneProperty =
            listOf(
                RebuildProgress(RebuildState.CANCELLED, 7, 21),
                RebuildProgress(RebuildState.REBUILDING, 8, 21),
                RebuildProgress(RebuildState.REBUILDING, 7, 22),
            )
        differsInOneProperty.forEach { other ->
            assertNotEquals(other, progress)
        }
        assertNotEquals<Any>(progress, "rebuilding")
    }
}

class ProjectionChunkTest {
    private val project = ProjectId("P")
    private val one = Commit.Key("abc123")
    private val two = Commit.Key("def456")
    private val link = Link(one, CanonicalLinkType.BLOCKS, LinkTarget.Resolved(two), LinkOrigin.REPORTED)
    private val mention = Mention(null, MentionTarget.Number(SourceId("gitlab-its"), "12"))
    private val state = CurrentState(one, emptyList(), false)

    private fun chunk(
        entities: Set<EntityKey> = setOf(one, two),
        states: List<CurrentState> = listOf(state),
        links: List<Link> = listOf(link),
        mentions: Map<EntityKey, List<Mention>> = mapOf(one to listOf(mention)),
        rebuildMarker: IndexingRunId? = null,
    ) = ProjectionChunk(project, entities, states, links, mentions, rebuildMarker)

    @Test
    fun `a chunk holds all its properties`() {
        val chunk = chunk(rebuildMarker = IndexingRunId("R7"))
        assertEquals(project, chunk.projectId)
        assertEquals(setOf(one, two), chunk.entities)
        assertEquals(listOf(state), chunk.states)
        assertEquals(listOf(link), chunk.links)
        assertEquals(mapOf<EntityKey, List<Mention>>(one to listOf(mention)), chunk.mentions)
        assertEquals(IndexingRunId("R7"), chunk.rebuildMarker)
    }

    @Test
    fun `the last chunk may have no entity and a rebuild marker`() {
        val last =
            chunk(
                entities = emptySet(),
                states = emptyList(),
                links = emptyList(),
                mentions = emptyMap(),
                rebuildMarker = IndexingRunId("R7")
            )
        assertEquals(IndexingRunId("R7"), last.rebuildMarker)
    }

    @Test
    fun `a state, a link and a mention of an entity outside the chunk are rejected`() {
        assertFailsWith<IllegalArgumentException> { chunk(entities = setOf(two), links = emptyList(), mentions = emptyMap()) }
        assertFailsWith<IllegalArgumentException> { chunk(entities = setOf(two), states = emptyList(), mentions = emptyMap()) }
        assertFailsWith<IllegalArgumentException> { chunk(entities = setOf(two), states = emptyList(), links = emptyList()) }
    }

    @Test
    fun `two states of one entity are rejected`() {
        assertFailsWith<IllegalArgumentException> { chunk(states = listOf(state, state)) }
    }

    @Test
    fun `one link twice is rejected`() {
        assertFailsWith<IllegalArgumentException> { chunk(links = listOf(link, link)) }
    }
}
