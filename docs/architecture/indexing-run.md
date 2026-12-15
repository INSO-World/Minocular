# Indexing run

Granularity: one Indexing Run from a driving adapter, through `core`, to the Project configuration in `app`, the indexers and the store. A name in parentheses at a step names the port, the class or the function of `core` that carries the step. The ports are in [ports.md](./ports.md). Terms are defined in the root [CONTEXT.md](../../CONTEXT.md); the decisions behind this flow are in [ADR 0002](../adr/0002-append-only-facts-with-core-projections.md).

```mermaid
sequenceDiagram
    autonumber
    participant D as Driving adapter (cli, command endpoint)
    participant C as core (application layer, StartIndexingRunUseCase)
    participant P as app (outbound port ProjectCatalog)
    participant X as Indexer (outbound port)
    participant S as Store (outbound ports)

    D->>C: start run (Project id, Source kinds, run mode, optional Index window, optional Reset code)
    C->>P: load the Project and its Sources (ProjectCatalog)
    break ProjectCatalog holds no Project with the id
        C-->>D: UnknownProject, with the id of the Project, and no run begins
    end
    C->>S: begin run (one atomic call: check for an active Indexing Run or Rebuild of the Project whose Run lease holds, check the Index window, Reset if the code matches, claim)
    alt AlreadyActive
        C-->>D: rejected, with the id of the active run
    else WindowMismatch
        C-->>D: rejected, with the stored and the requested window, what a Reset would delete, and a Reset code
    else Started, with the Index window of the run: the requested Index window, or else the stored Index window of the Project
        C-->>D: run id
    end

    opt the user cancels the active run, also from a second process
        D->>C: cancel run (run id)
        C->>S: record the Cancellation (RunRegistry)
        C-->>D: Cancelling or NotActive
    end

    C->>C: order the Sources for the start: VCS, ITS, CI, and by Source id within one Source kind (startOrder, KindSources)
    C->>S: update run snapshot (each selected Source kind waiting, a warning for each selected Source kind without a Source)
    par each Source of the selected Source kinds: started in the start order, then read in parallel
        C->>S: update run snapshot (the Source kind of the Source is reading)
        C->>S: load Checkpoint
        loop each batch of the Source
            C->>X: read changes since the Checkpoint or the Index window start, up to the Index window end
            X-->>C: batch of Facts (provider data mapped to domain types), for a VCS Source with Commit stubs and Blobs
            C->>S: read the latest Facts for the keys of the batch (FactLog)
            C->>C: derive observed Facts, and count the distinct items of the batch (countItems)
            C->>S: append Facts, Commit stubs, Blobs and Checkpoint in one transaction
            C->>S: update run snapshot (state, items read, Provider total), and renew the Run lease once 30 s have passed since the last renewal
            S-->>C: continue, Cancellation recorded or Run lease lost
            C->>C: boundary between two batches: every other Source reads, and the read of this Source stops here when the run stops
        end
        C->>C: account of the Source: items examined, Facts by kind, outcome and warnings (SourceSummary.afterReading)
        C->>S: update run snapshot (the Source kind is done once its last Source is read, with its As-of time)
    end

    break an update answered that a Cancellation is recorded (indexing.md, section "Cancellation")
        C->>S: update run snapshot (each selected Source kind that holds a Source and is not done: cancelled)
        C->>S: save run summary as Cancelled, with no Rebuild (RunRegistry)
    end

    C->>S: read, page by page, the keys of the entities that the Facts after the Rebuild marker touched (FactLog)
    loop each chunk of the Rebuild
        C->>S: replay the Facts of the entities of the chunk, and read the Blobs that the File changes of the chunk name (FactLog)
        C->>X: find the Mentions in the stored texts of the chunk (MentionFinder)
        C->>C: compute Current state, Links and Ownership, resolve unresolved Links
        C->>S: write the projections of the chunk in one transaction, and the Rebuild marker with the last chunk
        C->>S: update run snapshot (Rebuild: entities recomputed, entities in total), and renew the Run lease once 30 s have passed since the last renewal
        S-->>C: continue, Cancellation recorded or Run lease lost
    end

    C->>S: save run summary (RunRegistry): per Source the range examined, items examined, Facts by kind, outcome and warnings,<br/>the Source kinds not read, Rebuild completed, failure reason of a failed run

    D->>C: get run status (the consumer polls)
    C->>S: read run snapshot
    C-->>D: snapshot per Source kind (state, items read, Provider total, As-of time) and of the Rebuild (state, entities recomputed, entities in total)
```

## Index window, Reset and Source state

The window check inside "begin run", decided in [ADR 0005](../adr/0005-index-window-and-reset.md). It runs inside the atomic call that also checks for an active run: an empty Project takes the requested window, and a Project with data keeps its window unless a matching Reset code is presented.

```mermaid
flowchart TD
    A(["start run: requested window, maybe a Reset code"]) --> B{"Does any Source of the Project hold a Fact or a Checkpoint?"}
    B -- "no, the Project is empty" --> C["the requested window, or all history if none, becomes the Index window"]
    B -- yes --> D{"Window absent, or equal to the stored one?"}
    D -- yes --> E["keep the stored window"]
    D -- no --> F{"Reset code presented?"}
    F -- no --> G[/"rejected: WindowMismatch with stored and requested window, per-Source counts a Reset would delete, and a Reset code"/]
    F -- yes --> H{"Does the code match the Project, the stored window, the requested window and the Project's latest run id?"}
    H -- no --> G
    H -- yes --> I["delete all of the Project's data and run records, set the requested window"]
    C --> J(["claim the run"])
    E --> J
    I --> J
```

The state of one Source for the Project's current Index window. A Reset moves every Source of the Project to Not indexed; the Sources the run then reads become Incomplete with their first batch.

```mermaid
stateDiagram-v2
    [*] --> NotIndexed
    NotIndexed: Not indexed (no Fact, no Checkpoint)
    Incomplete: Incomplete (data stored, no run has completed the Source)
    Indexed: Indexed (as-of time = start of the latest completing run)
    NotIndexed --> Incomplete: first batch appended
    Incomplete --> Incomplete: run interrupted, cancelled or failed: the next run continues from the Checkpoints
    Incomplete --> Indexed: a run completes the Source
    Indexed --> Indexed: a run completes the Source again, and the as-of time becomes the start of that run
    Incomplete --> NotIndexed: Reset
    Indexed --> NotIndexed: Reset
```

Scenarios that the contract tests of `RunRegistry` and the run flow must cover. `index` is the CLI command that starts an Indexing Run. Window A and window B are two different Index windows. Every row states the complete starting point, so no row depends on another. The Index window, its window flag and the Reset come after v1.0 ([ADR 0005](../adr/0005-index-window-and-reset.md), [`vision.md`](../project/vision.md), constraint C2); in v1.0 the window is all history, so the rows that pass a window flag or a Reset code describe the later behaviour.

| # | Starting point | The user runs | Result |
|---|---|---|---|
| 1 | The Project is empty: no Source holds a Fact or a Checkpoint. | `index` with no window flag | The Index window is set to all history, and the run starts. |
| 2 | The Project is empty. The process of an earlier run died before it stored a Fact or a Checkpoint. | `index` with window A | Window A is stored as the Index window. Nothing is deleted and no Reset code is needed. |
| 3 | The Index window is all history. The VCS Source is Incomplete after an interrupted run. | `index` with window A and no Reset code | `WindowMismatch` with a Reset code. The store is unchanged and no run record is written. |
| 4 | The Index window is all history. The VCS Source is Incomplete after an interrupted run. | `index` with no window flag | The run continues under all history. It reads each Ref from its Checkpoint, or from the window start where the Ref has no Checkpoint, until the VCS Source is Indexed. |
| 5 | The Index window is all history. The VCS Source is Incomplete after an interrupted run. | `index` with window A and the Reset code from the `WindowMismatch` of row 3 | All Facts, projections, Checkpoints and run records of the Project are deleted, window A is stored, and a full run for window A starts. |
| 6 | As in row 3, and a `WindowMismatch` returned Reset code C. Afterwards a run started, so the Project's latest run id differs from the run id that Reset code C was derived from. | `index` with window A and Reset code C | Rejected with a new `WindowMismatch` that carries a new Reset code. The store is unchanged. |
| 7 | Window A is stored and the VCS Source is Indexed. | `index` with window B that is narrower, wider, shifted, overlapping with or disjoint from window A | `WindowMismatch` with a Reset code. The store is unchanged until a second run presents the Reset code, as in rows 3 and 5. |
| 8 | Window A is stored and the VCS Source is Indexed. | `index` with a window that is written differently from window A but normalises to a range equal to that of window A (`2024-01-01` and `2024-01-01T00:00:00Z`) | The two windows are equal. The run proceeds under window A and no Reset code is needed. |
| 9 | A Reset was performed and its run failed. The VCS Source is Incomplete. | `index` with no window flag | The run continues from the Checkpoints stored since the Reset. No data deleted by the Reset returns. |
| 10 | A Reset was performed and its run was limited to the VCS Source kind. | A query of the Source states | The VCS Source is Incomplete or Indexed, and the ITS and CI Sources are Not indexed. |
| 11 | Project P holds the git Account `alice@example.org`, and Project Q holds a git Account `alice@example.org` of its own ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "entity identity"). Window A is stored for P, and a `WindowMismatch` for window B on P returned a Reset code. | `index` on P with window B and the Reset code from the `WindowMismatch` for window B | All Facts, projections, Checkpoints, run records and Accounts of P are deleted, including the git Account `alice@example.org` of P. The git Account `alice@example.org` of Q and every Fact of Q are unchanged. |

Notes on steps that the diagram cannot show:

- The Project id of step 1 comes from the Project configuration, which the Operator writes before the first Indexing Run of the Project ([`CONTEXT.md`](../../CONTEXT.md), Project).
- For a VCS Source, a Ref's Checkpoint is written only after the whole Walk of the Ref is loaded. Earlier batches append Facts, Commit stubs and Blobs, and no Checkpoint.
- The Walks of the Refs of one VCS Source run one after another, inside the read of the VCS Source ([`indexing.md`](./domains/indexing.md), section "Reading the Sources", rule 1).
- When the Call outcome of one Source ends the Indexing Run as Failed, `core` records a warning in the run snapshot at once, stops the read of every other Source at its next boundary between two batches, and then finishes the Indexing Run as Failed ([`indexing.md`](./domains/indexing.md), section "Reaction to a Call outcome").
- When a port throws while a Source reads, `core` stops the read of every other Source at its next boundary between two batches, finishes the Indexing Run as Failed with the exception as the reason of the failure, and throws the exception again. When the finish throws as well, `core` throws the exception of the port ([ADR 0007](../adr/0007-error-model.md), row 3). When ports throw for two Sources, `core` takes the exception of the Source that ends first as the reason of the failure, and attaches the exception of the Source that ends second as suppressed. [`indexing.md`](./domains/indexing.md), section "Cancellation", owns the end when a Call outcome or a Cancellation has stopped the Indexing Run before the exception.
- Decision (Product Owner, 2026-12-07, issue #7): the Run summary of a failed Indexing Run names each Source that `core` started, in the start order, with the items examined and the Facts by kind up to the moment when `core` stopped the read of the Source. A Source that `core` did not read to its end has no range examined, and its Source kind is a Source kind that the Indexing Run did not read. Example: the ITS Source `web-issues` answers Unauthorized after the VCS Source `backend-git` stored 1 batch of the Ref `main`. The Run summary names `backend-git` with 1 item examined and no range examined, and names VCS and ITS as not read.
- When the answer to an update of the run snapshot says that the Run lease is lost, `core` stops the read of every Source before the next append of the Source, appends nothing more and finishes nothing ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "lost Run lease"). An append that a Source began before the answer can still end. When an update of the run snapshot answers that the Run lease is lost, and a port throws before or after the answer, `core` throws the exception of the port again and finishes nothing.
- When the `Executor` rejects a step of the coroutine of one Source while the coroutine of the Indexing Run is active, `core` finishes the Indexing Run as Failed with the `CancellationException` of the rejection as the reason. Example: the queue of the `Executor` is full when `core` starts the ITS Source `web-issues`, so `core` never reads `web-issues`. An `Executor` that is shut down also rejects the next step of the coroutine of the Indexing Run, and `core` then finishes nothing ([ADR 0007](../adr/0007-error-model.md), amendment of 2026-12-09). When a port throws an exception other than a `CancellationException` before the `Executor` rejects the next step of the coroutine of the Indexing Run, `core` finishes the Indexing Run as Failed with the exception of the port as the reason.
- When the answer to an update of the run snapshot says that a Cancellation is recorded, `core` stops the Indexing Run at the next checkpoint-safe boundary and finishes the Indexing Run as Cancelled ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "Blob content and Cancellation"). [`indexing.md`](./domains/indexing.md), section "Cancellation", owns the steps of `core`, the last update of the run snapshot and the end when a Call outcome stops the Indexing Run as well.
- `RunRegistry` marks an active Indexing Run of the Project as Interrupted only when the Run lease of the active Indexing Run has expired (`CONTEXT.md`, Run lease).
- A cancelled, failed or interrupted Indexing Run skips its Rebuild or stops its Rebuild between two chunks, and the next Rebuild covers the Facts of the Indexing Run ([`indexing.md`](./domains/indexing.md), section "Rebuild").
- Outcomes of an outbound call that `core` understands (throttled until a time, unauthorized, unavailable) appear in the snapshot as warnings or as a failure.
- A run that examined zero items is reported with a warning, never as a plain "no changes". The one exception is a run over a closed Index window that was already read completely: it reports "window closed".
