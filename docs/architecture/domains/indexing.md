# Indexing

> Domain area `indexing` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), section "Indexing": Indexing Run, Run mode, Index window, Reset, Reset code, Source state, As-of time, Checkpoint, Cancellation, Interruption, Run summary, Rebuild, Rebuild marker. Ports ([`ports.md`](../ports.md)), each in the domain area `indexing`: `RunRegistry`; `FactLog` for the batches and the Rebuild; the Source ports `VcsSource`, `ItsSource` and `CiSource` that an Indexing Run pulls batches from; the read port `RunStatusReader`. The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `indexing` describes how an Indexing Run reads the Sources of one Project, and how the Indexing Run starts, resumes, ends and resets.

## Where the rules are

- The flow of one Indexing Run, from a driving adapter through `core` to the indexers and the store: [`indexing-run.md`](../indexing-run.md).
- The Index window, the Reset and the Source state: [ADR 0005](../../adr/0005-index-window-and-reset.md).
- The inbound ports that start, cancel and follow an Indexing Run: [`use-cases.md`](../use-cases.md), section "Inbound use cases".
- The Run lock and the atomic begin of an Indexing Run: port `RunRegistry` of [`ports.md`](../ports.md).
- The Run lock per Project and the Run lease: [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "concept review".
- The rebuild of the projections, which the domain area `indexing` orchestrates over every other domain area: `RebuildProjections` in [`use-cases.md`](../use-cases.md), section "Inbound use cases" ([`2026-11-23-concept-review.md`](../../review/2026-11-23-concept-review.md), decision 6b).
- The Rebuild at the end of each Indexing Run, and the Rebuild marker: section "Rebuild" below.
- The storage of the configuration fingerprint, the Source ids and the URLs of the last run (decision of 2026-12-02): `ProjectionChunk` carries the configuration fingerprint beside the Rebuild marker, and the store writes the fingerprint and the Rebuild marker with the last chunk; `RunRegistry.beginIndexingRun` stores the Source ids and the URLs of the Project; `RunStatusReader` returns the configuration fingerprint, the Source ids and the URLs. These signatures are the target shape, not the current code: `ProjectionChunk` holds no fingerprint, `RunRegistry.beginIndexingRun` takes no Source ids and no URLs, and `RunStatusReader` returns neither. The signatures land in `core` with the feature that reads the stored values, the `app` start check of the changed configuration fingerprint ([`use-cases.md`](../use-cases.md), row "Rebuild the projections").
- The order of the Sources of a Project is part of the configuration fingerprint (decision of 2026-12-02, corrected on 2026-12-03 after the review of pull request 33; the first decision excluded the order, which lets a Rebuild of the touched entities mix the old and the new Source order). Reordering the Sources changes the fingerprint, so `app` starts a Rebuild on its own of every entity of the Project ([`use-cases.md`](../use-cases.md), row "Rebuild the projections").

## Rebuild

Decision (Product Owner, 2026-11-26; [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "projections after the run"). Changed on 2026-11-27 by the amendment "Blob content and Cancellation" of ADR 0002: rule 1 names the Commit stubs and the Blobs.

1. An Indexing Run appends only Facts, Commit stubs, Blobs and Checkpoints. After the Indexing Run has read every Source of its selected Source kinds, the Indexing Run ends with a Rebuild.
2. The Rebuild of an Indexing Run recomputes the entities that have a Fact of an Indexing Run after the Rebuild marker, and every entity whose projection reads such an entity. Examples: the Ownership of the later File changes of a File, the Links whose target the Indexing Run appended, and the Reachable Commits after a Ref moved. Undecided: the entities that the projection of each domain area reads; the doc of each domain area names them before the code of its projection exists.
3. `RebuildProjections` starts a Rebuild on its own ([`use-cases.md`](../use-cases.md), section "Inbound use cases"). A Rebuild on its own after a change of the configuration fingerprint recomputes every entity of the Project. A Rebuild on its own for a Project whose Rebuild marker is older than the latest Indexing Run of the Project recomputes the entities of rule 2.
4. A Rebuild writes the projections in chunks, each chunk in one transaction. Between two chunks, the Rebuild updates the run snapshot and renews the Run lease once 30 s have passed since the last renewal. The Rebuild moves the Rebuild marker in the transaction of its last chunk. Decision (Product Owner, 2026-11-30): one chunk holds the Current states, the Links and the Mentions of the entities that the chunk names, and the store replaces the stored Current states, Links and Mentions of each named entity with the Current states, Links and Mentions of the chunk. The Ownership, the diff hunks and the Reachable Commits become part of a chunk with the feature that adds the type of each of the three projections to `core`. Undecided: the number of entities in one chunk; one chunk must end within the 2 min of a Run lease (`CONTEXT.md`, Run lease), and the benchmark of step R2 of [`roadmap.md`](../../project/roadmap.md) settles the number.
5. The run snapshot shows the progress of the Rebuild ([`use-cases.md`](../use-cases.md), row "Follow a run's progress").
6. Known limit: while a Rebuild runs, a query may read projections from before the Rebuild next to projections from the Rebuild.

| # | Starting point | What happens | Result |
|---|---|---|---|
| 1 | Project P declares the VCS Source V. The Rebuild marker of P is Indexing Run R6. | Indexing Run R7 of P reads V completely and appends 40 batches. | R7 recomputes the entities of rule 2 in its Rebuild and moves the Rebuild marker to R7 with the last chunk. R7 ends as Completed, and the Run summary states that the Rebuild completed. |
| 2 | Project P declares the VCS Source V. The Rebuild marker of P is Indexing Run R6. | Indexing Run R7 of P appends 10 batches of V, and the user cancels R7 while R7 reads V. | R7 stops at the next checkpoint-safe boundary, skips its Rebuild and ends as Cancelled. The Rebuild marker stays R6, and the Run summary states that the projections do not include the Facts of R7. The Rebuild of the next Indexing Run R8 covers the Facts of R7 and R8. |
| 3 | Project P declares the VCS Source V. The Rebuild marker of P is Indexing Run R6. Indexing Run R7 has read V completely, and the Rebuild of R7 has written chunk 1 of 3. | The user cancels R7. | The Rebuild stops after chunk 1, and R7 ends as Cancelled. The projections of chunk 1 stay written, and the Rebuild marker stays R6. The next Rebuild recomputes the entities of chunk 1 again. |
| 4 | Project P declares the VCS Source V. The Rebuild marker of P is Indexing Run R6. | The process of Indexing Run R7 dies while R7 reads V or rebuilds. | The Run lease of R7 expires, and the next begin of an Indexing Run or of a Rebuild on its own of P marks R7 as Interrupted. The Rebuild marker stays R6, and the next Rebuild covers the Facts of R7. |
| 5 | Project P declares the VCS Source V. The Rebuild marker of P is Indexing Run R6. Indexing Run R7 has read V completely. | The store reports a full disk while the Rebuild of R7 writes a chunk. | `StartIndexingRunUseCase` finishes R7 as Failed ([ADR 0007](../../adr/0007-error-model.md), row 3). The Rebuild marker stays R6, and the next Rebuild covers the Facts of R7. |
| 6 | The Rebuild marker of Project P is Indexing Run R7, the latest Indexing Run of P. The Operator changes the diff algorithm from `myers` to `histogram`. | `app` starts. | `app` starts a Rebuild on its own of every entity of P, because the configuration fingerprint of P changed. The Rebuild recomputes the diff hunks and the Ownership of every File change, and leaves the Rebuild marker at R7. `app` stores the new configuration fingerprint. |
| 7 | The Rebuild marker of Project P is Indexing Run R6. Indexing Run R7, the latest Indexing Run of P, ended as Interrupted. The configuration fingerprint of P is unchanged. | `app` starts. | `app` starts a Rebuild on its own of the entities of rule 2, because the Rebuild marker R6 is older than R7. The Rebuild moves the Rebuild marker to R7. |

## Reaction to a Call outcome

Decision (Product Owner, 2026-12-02): `core` reacts to each Call outcome (the outcomes of [ADR 0007](../../adr/0007-error-model.md), row 2) as the table states. `core` leaves the Checkpoints valid in every case, so the next Indexing Run resumes from them. Each Indexing Run records its warnings in the run snapshot ([`use-cases.md`](../use-cases.md), row "Follow a run's progress").

| Call outcome | Reaction of `core` |
|---|---|
| Throttled until a point in time | `core` waits until that point in time, reads the batch again, and records one warning for each wait. During the wait `core` renews the Run lease and accepts a Cancellation. When the Provider states no point in time, or a point more than 15 minutes ahead, `core` ends the run as Failed with a warning (decision of 2026-12-02, review of pull request 33). |
| Unauthorized | `core` ends the run as Failed, with no retry, because waiting cannot make the Provider accept the token. |
| Unavailable | `core` tries the call again after 1 s, then after 10 s, then after 60 s, and ends the run as Failed after the third retry. |

## Count check

Decision (Product Owner, 2026-12-02): the Run summary compares, for each Source and each item type, the Provider total with the stored count plus the skipped count (goal G4). The stored count is the number of items the store holds as present for that Source and item type after the run, not the number of items this run read, so a full run and an incremental run each pass this one comparison. Example: an incremental VCS run reads 3 new Commits of a Ref whose head git reports with `git rev-list --count` as 5094; the stored count after the run is 5094 and the count check passes. A Provider that reports no total for an item type yields the case "no total available". The Checkpoint of a Source also advances past a skipped item; the skipped item stays visible in the Run summary and in the count check, and a later full run reads it again. The Run summary reports each case as the table states.

| Case | What the Run summary reports |
|---|---|
| The Provider total equals the stored count plus the skipped count | No difference; the count check for that item type passes. |
| The Provider total differs from the stored count plus the skipped count | A warning that names the Source, the item type, the Provider total, the stored count and the skipped count. |
| The Provider reports no total, for example a GitLab list of more than 10,000 items | "no total available" for that item type. |
| The run skipped an item | The item in `skippedItems` of the Run summary, each with its `SkipReason`; the CLI writes each skipped item to the log output. |

## Invariants

The invariants of the domain area. The numbers are the numbers of the index in [`domain-model.md`](../domain-model.md), section "Invariants", which also defines the columns.

| # | Rule | Owner of the rule | Where Binocular enforces the rule | Test that proves the rule |
|---|---|---|---|---|
| 4 | At most one Indexing Run or Rebuild on its own is active per Project, and `RunRegistry` marks an Indexing Run or a Rebuild on its own as Interrupted only when the Run lease of the Indexing Run or the Rebuild has expired. | [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendments "concept review" and "projections after the run"; [`domain-model.md`](../domain-model.md), section "Consistency boundaries" | Store contract of `RunRegistry` | `core-testkit`: two concurrent begins for one Project yield exactly one `Started`, also when one of the two begins is a begin of a Rebuild on its own; two concurrent begins for two Projects yield two `Started`; a begin while the Run lease of the active Indexing Run or Rebuild of the Project holds yields `AlreadyActive` and leaves the active Indexing Run or Rebuild active. |
| 5 | A run that requests an Index window other than the stored Index window, without the matching Reset code, changes nothing. | [ADR 0005](../../adr/0005-index-window-and-reset.md) | Store contract of `RunRegistry` | `core-testkit`: the begin returns `WindowMismatch`, and the store holds the same data as before the begin. |
| 6 | Only `core` advances a Checkpoint, and the Checkpoint of a Ref advances only after the whole walk of the Ref is stored. | [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), decision "Checkpoints are typed values defined in `core`" | `core` rule; type: an adapter receives no operation that writes a Checkpoint | `core` unit test: a walk that fails after batch 1 of 3 leaves the Checkpoint of the Ref at its value before the walk. |
| 17 | The store appends a Fact of an ITS Source or a CI Source only when the own time of the Fact lies inside the Index window, and a VCS Walk returns the Facts of only the Commits whose author date lies inside the Index window, and a Commit stub with the hash and the parent Commits for every other Commit of the Walk ([`2026-11-23-concept-review.md`](../../review/2026-11-23-concept-review.md), decision 10b). | [ADR 0005](../../adr/0005-index-window-and-reset.md) | Contract suites of `VcsSource`, `ItsSource` and `CiSource` | Contract suites of `VcsSource`, `ItsSource` and `CiSource`. |
| 18 | An entity that begins before the Index window has Truncated history and exactly one Baseline fact for each of the attributes number, title, author and state. | [ADR 0005](../../adr/0005-index-window-and-reset.md) | Contract suite of `ItsSource` | Contract suite of `ItsSource`. |
| 20 | Only a Rebuild that completes moves the Rebuild marker, and the Rebuild moves the Rebuild marker to the latest Indexing Run whose Facts the Rebuild covered. | Section "Rebuild" | `core` rule; store contract of `FactLog` | `core` unit test: a Rebuild that fails after chunk 1 of 3 leaves the Rebuild marker unchanged, and the next Rebuild covers the Facts of both Indexing Runs; `core-testkit`: the store moves the Rebuild marker only in the transaction of the last chunk. |

Decision (Product Owner, 2026-11-22) for rule 18: a Baseline fact is an ordinary Observed fact of one attribute, marked as a Baseline fact. Example: the Index window starts on 2026-01-01, the GitLab Issue `#3` of ITS Source S was opened on 2025-06-01, and Indexing Run R7 reads `#3` at 2026-11-20T10:00Z; the store appends four Baseline facts from 2026-11-20T10:00Z: number `3`, title "Old bug", the Link "authored by" to the Account `bob`, and `state` `opened`. A later title change appends an ordinary Fact about the title. Rejected: one Baseline fact that holds four attributes, because a Fact states one value of one attribute ([`recording.md`](recording.md), section "The shape of a Fact").
