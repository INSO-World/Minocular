package at.ac.inso.busy.binocular.core.indexing.domain

import at.ac.inso.busy.binocular.core.project.domain.Source
import at.ac.inso.busy.binocular.core.project.domain.SourceKind
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import at.ac.inso.busy.binocular.core.project.domain.aSource
import at.ac.inso.busy.binocular.core.recording.domain.EntityKind
import at.ac.inso.busy.binocular.core.recording.domain.TestKey
import at.ac.inso.busy.binocular.core.recording.domain.aFact
import at.ac.inso.busy.binocular.core.vcs.domain.Blob
import at.ac.inso.busy.binocular.core.vcs.domain.Commit
import at.ac.inso.busy.binocular.core.vcs.domain.CommitStub
import java.time.Duration
import java.time.Instant

/** A batch of a Walk with one Fact about each Commit. */
fun aVcsBatch(
    source: Source = aSource(),
    commits: List<Commit.Key> = listOf(Commit.Key("4b825dc642cb6eb9a060e54bf8d69288fbee4904")),
    commitStubs: List<CommitStub> = emptyList(),
    blobs: List<Blob> = emptyList(),
) = VcsBatch(commits.map { aFact(SourceRef(source.projectId, source.id), it) }, commitStubs, blobs)

/** A batch of an ITS Source or a CI Source with one Fact about each item. */
fun anItemBatch(
    source: Source = aSource("web-issues", SourceKind.ITS),
    kind: EntityKind = EntityKind.ISSUE,
    items: List<String> = listOf("#1"),
    reachedUpTo: Instant = Instant.parse("2026-11-20T10:00:00Z"),
    providerTotal: Long? = null,
) = ItemBatch(items.map { aFact(SourceRef(source.projectId, source.id), TestKey(kind, it)) }, reachedUpTo, providerTotal)

/** A sequence that answers each batch with success. */
fun <T> aBatchSequence(vararg batches: T): FakeBatches<T> = FakeBatches(batches.map { batch -> { CallResult.Success(batch) } })

fun aRunLease(
    renewedAt: Instant = Instant.parse("2026-12-04T10:00:00Z"),
    until: Instant = renewedAt.plus(Duration.ofMinutes(2)),
) = RunLease(renewedAt, until)
