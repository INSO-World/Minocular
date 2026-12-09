# How indexing works

This page explains one Indexing Run in plain steps. The page adds no rule. The exact flow is in [`indexing-run.md`](./indexing-run.md). The words are in [`CONTEXT.md`](../../CONTEXT.md), and [`docs/README.md`](../README.md) explains the key terms.

Two more words help. An indexer is an adapter that reads one Source and maps the data of the Source to Facts. The store is the database that keeps the Facts.

## The steps

1. A user starts an Indexing Run for one Project with the CLI command `index`. In v1.0 only the CLI starts runs ([`use-cases.md`](./use-cases.md), section "Inbound use cases").
2. `core` asks the store to begin the run. At most one run is active for each Project ([`indexing.md`](./domains/indexing.md), invariant 4).
3. `core` rejects the run when another run of the Project is active. A Project with data has a stored Index window. `core` also rejects a run whose Index window differs from the stored Index window ([ADR 0005](../adr/0005-index-window-and-reset.md)).
4. `core` starts every Source of the run: first the VCS Sources, then the ITS Sources, then the CI Sources. The Sources then read in parallel ([`indexing.md`](./domains/indexing.md), section "Reading the Sources"). For each Source, `core` loads the Checkpoint.
5. `core` asks the indexer for the next batch of changes since the Checkpoint. When no Checkpoint exists, `core` asks for changes since the start of the Index window. `core` pulls the batches. An indexer never pushes ([`ports.md`](./ports.md)).
6. The indexer maps the data of the Provider to Facts and returns the batch to `core`.
7. `core` compares the batch with the stored Facts. `core` adds an observed Fact for each change that the Provider does not report.
8. `core` tells the store to append the Facts and the Checkpoint of the batch in one transaction. For a VCS Source, the transaction also holds Blobs and Commit stubs. A Blob is the content of a file. A Commit stub holds the hash and the parents of a Commit outside the Index window ([`indexing.md`](./domains/indexing.md), invariant 17).
9. After each batch, `core` updates the run snapshot, which is the stored progress of the run. `core` repeats steps 5 to 8 for each Source until the Source is read. Between two batches of one Source, every other Source of the run reads.
10. When every Source is read, `core` starts the Rebuild. The Rebuild computes the Current state, the Links and the Ownership of the touched entities again ([`indexing.md`](./domains/indexing.md), section "Rebuild").
11. At the end, `core` saves the Run summary. The summary says what the run read and stored for each Source, and lists every warning.
12. The user follows the run by polling the run snapshot. Binocular pushes nothing ([`context.md`](./context.md)).

```mermaid
flowchart TD
    A["1. The user starts a run with the CLI"] --> B["2-3. core begins the run, or rejects it"]
    B --> C["4. core starts every Source: VCS, then ITS, then CI.<br/>The Sources read in parallel.<br/>core loads the Checkpoint of each Source"]
    C --> D["5-6. core pulls a batch of Facts of one Source from the indexer"]
    D --> E["7-8. core adds observed Facts, and the store appends the batch"]
    E -->|"the Source has more changes"| D
    E -->|"every Source is read"| F["10. core rebuilds the Current state, the Links and the Ownership"]
    F --> G["11. core saves the Run summary"]
```

## Six things to remember

- A run never changes or removes a stored Fact. Only a Reset deletes the data of a Project ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), [ADR 0005](../adr/0005-index-window-and-reset.md)).
- A Project has one Index window. A run that asks for another window is rejected, and the rejection carries a Reset code. A second run with that code deletes the data of the Project and starts again ([ADR 0005](../adr/0005-index-window-and-reset.md)).
- A Checkpoint advances only after the data that the Checkpoint covers is stored. A Walk is the traversal of one Ref from its newest Commit back to its Checkpoint. The Checkpoint of a Ref advances after the whole Walk is stored ([`indexing.md`](./domains/indexing.md), invariant 6).
- An incremental run reads only what changed since the Checkpoint and cannot see deletions. A full run reads the whole Index window again. A Provider offers no complete list of changes, so a full run is the repair ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md)).
- A run can stop before the end. A Cancellation stops the run at the next safe point. An Interruption happens when the process dies. In both cases the Checkpoints stay valid, and the next run continues from them ([`CONTEXT.md`](../../CONTEXT.md)).
- A Provider can throttle `core`, refuse `core` or be unreachable. `core` treats each case as an outcome, not as a crash. The outcome shows in the run snapshot as a warning or as a failure ([`indexing-run.md`](./indexing-run.md)).

## Which module does what

- [`driving/cli`](../../driving/cli/) starts the run and follows the run.
- [`core`](../../core/) controls the run.
- [`indexer/git/gix`](../../indexer/git/gix/), [`indexer/github`](../../indexer/github/) and [`indexer/gitlab`](../../indexer/gitlab/) read the Sources.
- [`infrastructure/sql`](../../infrastructure/sql/) stores the Facts, the Commit stubs, the Blobs, the Checkpoints and the run snapshot. The module also stores the results of the Rebuild.
- [`app`](../../app/) wires the modules together.

## Read more

- [`indexing-run.md`](./indexing-run.md): the full sequence, the Index window flow, the Source states and the scenarios of the contract tests.
- [`indexing.md`](./domains/indexing.md): the rules of the domain area `indexing`.
- [`recording.md`](./domains/recording.md): how a statement of a Source becomes a Fact.
- Facts by example for [`gix`](../../indexer/git/gix/docs/facts-by-example.md), [`github`](../../indexer/github/docs/facts-by-example.md) and [`gitlab`](../../indexer/gitlab/docs/facts-by-example.md): one worked example for each indexer. Each example shows an answer of the Provider, the Facts, and the next run, which only appends.
- [`ports.md`](./ports.md): the ports that the steps above use.
