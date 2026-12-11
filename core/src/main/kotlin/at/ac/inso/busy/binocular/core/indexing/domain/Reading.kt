// The order in which an Indexing Run starts the Sources, and the items that it counts: `indexing.md`, section "Reading the Sources".
package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.Project
import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.Fact
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub

/** One selected Source kind and the Sources of the Project of that kind, in the ascending order of their Source ids. */
data class KindSources(
    val kind: SourceKind,
    val sources: List<Source>,
)

/**
 * The selected Source kinds in the order in which an Indexing Run starts their Sources: VCS, ITS, CI, each with the Sources of the
 * Project of that kind in the ascending order of their Source ids (rules 1 and 2 of `indexing.md`, section "Reading the Sources").
 * The order of the Sources in the Project configuration changes nothing. A selected Source kind of which the Project holds no Source
 * keeps its place, with no Source.
 */
fun startOrder(
    project: Project,
    kinds: SelectedSourceKinds,
): List<KindSources> =
    kinds.kinds.sortedBy { it.startRank() }.map { kind ->
        KindSources(kind, project.sources.filter { it.kind == kind }.sortedBy { it.id.value })
    }

// An exhaustive `when`, so that a new Source kind does not compile until it has its place in the start order.
private fun SourceKind.startRank(): Int =
    when (this) {
        SourceKind.VCS -> 0
        SourceKind.ITS -> 1
        SourceKind.CI -> 2
    }

/** The number of distinct items of one batch of a Source of the kind: rule 3 of `indexing.md`, section "Reading the Sources". */
fun countItems(
    kind: SourceKind,
    facts: List<Fact>,
    commitStubs: List<CommitStub> = emptyList(),
): Long {
    val itemKinds = ITEM_KINDS.getValue(kind)
    val items = facts.map { it.entity }.filter { it.kind in itemKinds } + commitStubs.map { it.commit }
    return items.distinct().size.toLong()
}

private val ITEM_KINDS =
    mapOf(
        SourceKind.VCS to setOf(EntityKind.COMMIT),
        SourceKind.ITS to setOf(EntityKind.ISSUE, EntityKind.CHANGE_REQUEST),
        SourceKind.CI to setOf(EntityKind.PIPELINE_RUN),
    )
