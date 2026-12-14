---
status: "partly deprecated"
deprecated: "the port signatures: the name of each outbound port, its operations, and the parameters and results of each operation"
deprecated-on: "2026-12-02"
superseded-by: "the interfaces in the package application.port.outbound of each domain area of core (core/src/main/kotlin/at/ac/inso/busy/binocular/core/)"
in-force: "what each port must do, the implementers, the column 'The suite proves', the section 'Lists' and the section 'Decisions this view fixes'"
---

# Outbound ports

**Deprecated on 2026-12-02: the port signatures on this page.** The skeleton of `core` compiles. The interfaces in the package `application.port.outbound` of each domain area of `core` own the name of each outbound port, its operations, and the parameters and the results of each operation. When this page and an interface disagree about a signature, the interface is right, and the disagreement is no drift. The rest of this page stays in force: what each port must do, the implementers, the column "The suite proves", the section "Lists" and the section "Decisions this view fixes".

Granularity: the ports `core` defines for the outside world, which adapter implements each, and what its contract suite proves. Inbound ports (what drives `core`) are in [use-cases.md](./use-cases.md); modules are in [modules.md](./modules.md); the flow over these ports is in [indexing-run.md](./indexing-run.md). The words are the [glossary](../../CONTEXT.md).

```mermaid
flowchart LR
    inbound["inbound ports: see use-cases.md"]
    core["core: application layer"]

    subgraph ports["outbound ports (defined in core)"]
        vcs["VcsSource"]
        its["ItsSource"]
        ci["CiSource"]
        qa["QaSource, Proposal (goal G16)"]
        log["FactLog"]
        reg["RunRegistry"]
        read["read ports, such as CurrentStateReader, EntityFactReader and EntityListReader"]
        vcsread["VcsProjectionReader (read)"]
        cat["ProjectCatalog"]
        diff["DiffEngine"]
        mf["MentionFinder"]
    end

    gix["git/gix"]
    github["github"]
    gitlab["gitlab"]
    jira["jira, Proposal (goal G18)"]
    sonar["sonar, Proposal (goal G16)"]
    sql["sql"]
    arango["arangodb, read-only"]
    app["app"]
    graphql["graphql"]
    cli["cli"]
    legacy["legacy"]
    layer["Proposal (ADR 0006): Pseudonymization layer in core, a decorator of the read ports, wired by app when the switch is on"]

    inbound --> core
    core -->|pulls batches| vcs
    core -->|pulls batches| its
    core -->|pulls batches| ci
    core -->|pulls batches| qa
    core -->|appends Facts, Commit stubs, Blobs and Checkpoints, reads the latest Facts and Blobs| log
    core -->|begins, cancels and ends runs, begins and ends Rebuilds| reg
    core -->|writes projections in a Rebuild| log
    core -->|loads| cat
    core -->|computes diff hunks| diff
    core -->|finds Mentions in a Rebuild| mf

    gix -->|implements| vcs
    gix -->|implements| diff
    github -->|implements| its
    github -->|implements| ci
    gitlab -->|implements| its
    gitlab -->|implements| ci
    github -->|implements| mf
    gitlab -->|implements| mf
    jira -->|implements| mf
    jira -->|implements| its
    sonar -->|implements| qa
    sql -->|implements| log
    sql -->|implements| reg
    sql -->|implements| read
    arango -->|implements| read
    sql -->|implements| vcsread
    app -->|implements| cat

    graphql -->|queries, switch off| read
    graphql -->|queries, switch on| layer
    layer -->|implements and calls| read
    cli -->|polls run snapshot| read
    legacy -->|queries| read
    legacy -->|queries git projections| vcsread
```

## The ports and their contract suites

Every implementation of a port passes the same suite from `core-testkit`. A port without a suite is incomplete (ADR 0001).

| Port (deprecated name) | What it does | Implemented by | The suite proves |
|---|---|---|---|
| `VcsSource` | List Refs; walk one Ref since its Checkpoint as a sequence of batches that `core` closes, keeping only Commits whose author date is in the Index window (ADR 0005), and returning a Commit stub for every other Commit of the walk ([`indexing.md`](./domains/indexing.md), invariant 17); each batch carries, once for each hash, the content of every Blob that a File change of a Commit of the batch names as the old or the new content (ADR 0002, amendment "Blob content and Cancellation"); test the connection | `gix` | for each fixture repository, the walk returns the Facts that the fixture lists; a walk resumes from a Checkpoint; a walk returns Facts only of Commits whose author date is in the Index window, and a Commit stub for every other Commit of the walk; each batch carries the content of every Blob that a File change of the batch names, equal to the content in the fixture repository; two walks of two VCS Sources on two threads in parallel return the Facts, the Commit stubs and the Blobs that the two walks return one after another (decision of 2026-12-07, section "Decisions this view fixes") |
| `ItsSource` | Read Issues, Change Requests and Notes since the later of a Checkpoint and the Index window start, up to the Index window end (ADR 0005); test the connection | `github`, `gitlab`; proposed: `jira` (goal G18) and the GitLab archive adapter inside `gitlab` (goal G15) | incremental versus full; "no longer present" Facts in a full run, only for stored entities inside the Index window; only events whose own time is in the Index window become Facts; an entity that begins before the Index window gets Truncated history and one Baseline fact for each of the attributes number, title, author and state; two reads of two ITS Sources on two threads in parallel return the Facts that the two reads return one after another (decision of 2026-12-07, section "Decisions this view fixes") |
| `CiSource` | Read Pipeline Runs, and, proposed by goal G17 of [`vision.md`](../project/vision.md), the test results of each Pipeline Run, since the later of a Checkpoint and the Index window start, up to the Index window end (ADR 0005); test the connection | `github`, `gitlab`; proposed: the GitLab archive adapter inside `gitlab` (goal G15) | a retry stays one Pipeline Run, and a retried job is a new Pipeline Job ([`ci.md`](./domains/ci.md), section "Pipeline Run and Pipeline Job"); a read resumes from a Checkpoint; only Pipeline Runs whose own time is in the Index window become Facts; two reads of two CI Sources on two threads in parallel return the Facts that the two reads return one after another (decision of 2026-12-07, section "Decisions this view fixes") |
| `QaSource`, Proposal ([`vision.md`](../project/vision.md), goal G16) | Read the code-quality analyses of a Project and the Commit that each analysis ran on | `sonar` | Undecided: the suite; goal G16 leaves open which data the backend stores |
| `FactLog` | Append one batch (Facts, Commit stubs, Blobs and Checkpoint) of an Indexing Run in one transaction, and throw when the Indexing Run is not the active Indexing Run of its Project any more; read a Checkpoint; read the Commit stubs of a batch of Commits; read the content of a batch of Blobs of one Project by hash; read the latest Fact for each (Source, key of the entity, attribute) of a batch, in the order of [`recording.md`](./domains/recording.md), section "Current state" (decision 4b); read the unresolved Links of a batch of target keys (decision 4c; [`links.md`](./domains/links.md), section "Mention"); read, page by page, the keys of the entities that a Fact of an Indexing Run after the Rebuild marker touched (decision of 2026-11-30: the first Indexing Run of a Project touches every entity of the Project, so `core` never holds all touched keys in one answer of the store); replay the Facts of a batch of entities; write one chunk of projections of an Indexing Run or a Rebuild on its own in one transaction, and the Rebuild marker with the last chunk of a Rebuild, and throw when the Indexing Run or the Rebuild on its own is not active any more ([`indexing.md`](./domains/indexing.md), section "Rebuild"). The Pseudonymization layer never wraps `FactLog`. | `sql` | an append of Indexing Run R7 after the begin of Indexing Run R8 of the Project of R7 throws and leaves the store unchanged; an append that overlaps the begin of R8 commits before the begin or throws; append is idempotent by Fact identity and all-or-nothing, Commit stubs and Blobs included; the store keeps one content for each hash in each Project, also after two appends of one Blob; the Blob read returns the content of each requested Blob that the Project holds, and nothing for a hash that the Project does not hold; one Fact yields one Fact identity in every store (the canonical encoding of each value type is the table in [`recording.md`](./domains/recording.md), section "Encoding a value for its digest", decisions of 2026-12-02 and 2026-12-09); the latest-Fact read returns for each key the Fact that the order of the Current state makes the latest, and nothing for a key without a Fact, which differs from a Fact with the value ∅ (decided on 2026-12-02: the order of two Facts with one point in time, rules 1 and 2 of [`recording.md`](./domains/recording.md), section "Current state"); the unresolved-Link read returns exactly the unresolved Links of each target key; the pages of the touched keys together hold each touched key exactly once, also when the Rebuild writes a chunk between two pages; a chunk is written completely or not at all; a chunk of Indexing Run R7 after the begin of Indexing Run R8 of the Project of R7 throws and leaves the projections and the Rebuild marker unchanged; the Rebuild marker moves only with the last chunk of a Rebuild; two appends of two Sources of one Indexing Run on two threads in parallel both commit, and the store then holds each batch of the two appends, as after two appends one after another (decision of 2026-12-07, section "Decisions this view fixes") |
| `RunRegistry` | Begin an Indexing Run (`Started`, `AlreadyActive` or `WindowMismatch` with a Reset code, in one atomic call that also checks the Project's Index window and, when a matching Reset code is presented, deletes the Project's data and sets the new window); begin a Rebuild on its own (`Started` or `AlreadyActive`, with no check of the Index window); update the run snapshot and renew the Run lease, and answer that the Indexing Run or the Rebuild on its own continues, that a Cancellation of the Indexing Run is recorded, or that the Run lease is lost because the Indexing Run or the Rebuild is not active any more; record a Cancellation of an Indexing Run by the id of the Indexing Run, and answer `Cancelling`, or `NotActive` when no Indexing Run with the id is active or the Run lease of the Indexing Run has expired; finish an active Indexing Run with its Run summary as Completed, Cancelled or, with the reason, Failed; finish an active Rebuild on its own as Completed or, with the reason, Failed ([ADR 0007](../adr/0007-error-model.md), row 3); at the next begin for the Project, mark as Interrupted an Indexing Run or a Rebuild on its own whose Run lease has expired. Decision (Product Owner, 2026-11-30): no two Indexing Runs of one store have one id, and no two Rebuilds on their own of one store have one id, across every Project; `RunRegistry` never gives the id of an Indexing Run to a later Indexing Run, or the id of a Rebuild on its own to a later Rebuild on its own, also after a Reset. Reason: a Cancellation and a finish name no Project, and an id that `RunRegistry` gives twice would make a Reset code from before a Reset valid again, and would let a process that lost its Run lease append to a later Indexing Run. Decision (Product Owner, 2026-12-07, issue #7): `Started` carries the Index window that the Indexing Run reads: the requested Index window, or, when the start names no Index window, the stored Index window of the Project, which is all history for a Project without data ([ADR 0005](../adr/0005-index-window-and-reset.md)); `core` reads every Source of the Indexing Run with this Index window. Example: the stored Index window of Project P starts at 2024-01-01T00:00Z, and the Operator starts `index` without a window flag; `RunRegistry` answers `Started` with the Index window that starts at 2024-01-01T00:00Z. | `sql` | invariant 4 of [`indexing.md`](./domains/indexing.md), also when one of two concurrent begins for one Project begins a Rebuild on its own; a begin without a requested Index window answers `Started` with the stored Index window of the Project, and with all history for a Project without data; a begin with a requested Index window that equals the stored Index window answers `Started` with that Index window; a finish of an Indexing Run or a Rebuild on its own that is not active any more throws and changes nothing; a mismatched window without a matching Reset code changes nothing; a stale code is rejected; a Reset deletes only that Project's data, including the Accounts, the Blobs and the projections of that Project, and is all-or-nothing; an interrupted first run does not bind an otherwise empty Project; after a `Cancelling` answer, the next update of the run snapshot of the Indexing Run answers that a Cancellation is recorded; a Cancellation with an id without an active Indexing Run, or with the id of an Indexing Run whose Run lease has expired, answers `NotActive` and records nothing; two Indexing Runs of two Projects have two ids; an Indexing Run that begins with a Reset has an id that no Indexing Run before the Reset had; a Rebuild on its own has an id that no earlier Rebuild on its own had |
| read ports | Current state (with Truncated history) through `CurrentStateReader`, the Facts of an entity in time order with every Provider attribute (ADR 0002, amendments "reading Facts" and "reading") through `EntityFactReader`, Links, Mentions, the run snapshot, each Project's Index window, each Source's Source state and as-of time, and the end of the latest ended Indexing Run that selected the kind of each Source, all **batch by id**; and the lists of section "Lists" through `EntityListReader` | `sql`; `arangodb`, read-only (decision of the review meeting, 2026-11-24, in [`roadmap.md`](../project/roadmap.md), section "Settled by the review meeting of 2026-11-24") | every store gives identical answers for one set of Facts; a list that no Indexing Run appends to while the list is read returns every matching key exactly once, in the order of section "Lists" |
| `VcsProjectionReader` | Read the git projections that the Legacy mount needs and `CurrentStateReader` does not return (decision of 2026-12-02): for each `FileChange` key, the diff hunks, the additions, the deletions, the line count and the Ownership; for each `Commit` key, whether the Commit is a Reachable Commit; for each `Ref` key, the files at the head of the Ref. `core` returns raw numbers; the Legacy mount builds every Legacy presentation value. `driving/legacy` reads the keys page by page, loads the Current states, and sorts by the author date itself. Read **batch by id**. | `sql` | a ProjectionChunk read equals the Ownership, the diff hunks, the line counts and the reachability that `core` computed for the keys of the batch; a key that no chunk names returns no answer |
| `MentionFinder` | Find the Mentions in one stored text, such as a commit message, the body of an Issue or the body of a Note, in the syntax of one Provider, such as `#12` for GitHub and GitLab and `SHOP-123` for Jira ([`links.md`](./domains/links.md), section "Mention") | `github`, `gitlab`; proposed: `jira` (goal G18) | for each Provider, the Mentions found in a fixed list of texts equal the expected Mentions; a text without a Mention yields none |
| `DiffEngine` | Compute the diff hunks of an old Blob and a new Blob with one diff algorithm, `myers` (the default, decision of 2026-12-02, constraint C12) or `histogram` ([`vcs.md`](./domains/vcs.md), section "Commit, File, File change and Blob", point 5) | `gix` | for each diff algorithm, the diff hunks equal the diff hunks of `git diff` with that diff algorithm for the two Blobs; with `myers`, the Ownership that `core` computes from the diff hunks matches `git blame -p` on the parity repository (constraint C4 of [`vision.md`](../project/vision.md)) |
| `ProjectCatalog` | Projects and their Sources, from configuration; the Sources of each Project in the order of the Project configuration ([`project.md`](./domains/project.md), section "The order of the Sources") | `app` | none: it is configuration, not a store |

Decision (Product Owner, 2026-12-02, goal G4): every batch a Source port returns carries its skipped items, each a `SkippedItem(kind, providerId, reason)` with the reason `rate limit`, `missing permission`, `unreadable item` or `unknown`, and the Provider totals that the Provider reports per Source and item type: the GitHub GraphQL field `totalCount` of Issues and Change Requests, the GitHub REST field `total_count` of workflow runs, the GitLab response header `X-Total`, and `git rev-list --count` per Ref. A Provider that reports no total, such as a GitLab list of more than 10,000 items, yields no entry, and the count check answers "no total available" ([`indexing.md`](./domains/indexing.md), section "Count check"). These fields are the target shape, not the current code: `core` holds no `SkippedItem` type, `ItemBatch` holds one `providerTotal`, `VcsBatch` holds no total, and `RefHead` holds only the Ref and its Commit. The types land in `core` with the feature that adds the count check and the Run summary, in the same change that extends these signatures: each batch carries its skipped items, each batch carries the Provider totals per Source and item type, and the VCS walk reports the Commit count it read for the Ref, because `VcsSource.refs` answers before the walk starts and cannot carry that count. The reason `rate limit` applies only when the Provider refuses one item for rate limit after `core` applied the Throttled rule of [`indexing.md`](./domains/indexing.md), section "Reaction to a Call outcome"; a Call that ends in a wait yields no skipped item.

In `core`, each port is a Kotlin interface in one domain area. `project`: `ProjectCatalog`. `recording`: the read ports `CurrentStateReader`, `EntityFactReader` and `EntityListReader`. `vcs`: `DiffEngine` and the read port `VcsProjectionReader` (decision of 2026-12-02; the port joins `core` when `core` holds the Ownership, the diff hunks and the Reachable Commits). `links`: `MentionFinder` and the read ports `LinkReader` and `MentionReader`. `indexing`: `VcsSource`, `ItsSource`, `CiSource`, `FactLog`, `RunRegistry` and the read port `RunStatusReader`; `RunRegistry.beginIndexingRun` stores the Source ids and the URLs of the Project, and `RunStatusReader` returns them together with the configuration fingerprint of the last `ProjectionChunk` (decision of 2026-12-02). `QaSource` and the Pseudonymization layer have no interface.

## Lists

Decision (Product Owner, 2026-11-26; [ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "reading"): a list is a read port that returns the keys of entities, page by page. The caller loads the entities through the read ports that batch by id.

1. One call lists the entities of one kind of entity of one Project.
2. The list holds the key of an entity when the entity has at least one Fact whose point in time lies at or after T1 and before T2. T1 and T2 are each a `java.time.Instant` in UTC. The call may restrict the Facts to the Facts of one Canonical attribute. Example: the Commits of Project P from `2026-11-01T00:00Z` to `2026-11-08T00:00Z` are the Commits whose committer date lies in the range, because every Fact of a Commit holds from the committer date ([`vcs.md`](./domains/vcs.md), point 6).
3. The call may name one Link filter: one Link type and one target key, such as `planned in` and (Jira ITS Source J, sprint `4711`). The list then holds only the keys of the entities that match both the time range and the Link filter.
4. A page holds at most the page size that the caller sets, and a cursor names the start of the next page. The list orders the keys ascending by the earliest point in time of the matching Facts of each entity, then by the key of the entity. Undecided: the maximum page size; decision 13a of [`2026-11-23-concept-review.md`](../review/2026-11-23-concept-review.md) settles the maximum page size with the query depth and cost limits before v2.0 starts.
5. `core` computes every grouping and every share, such as the Commits of each week or the contribution shares; the store only filters and sorts.
6. Known limit: while an Indexing Run appends Facts, a page may miss an entity whose earliest matching Fact the Indexing Run appends with a point in time before the cursor.

Proposal (ADR 0006): the Pseudonymization layer wraps the lists in the way that the Pseudonymization layer wraps every read port. Undecided: a Link filter whose target is an Account while a Pseudonymization switch is on; decision 13a settles the filter before v2.0 starts.

## Decisions this view fixes

Each is expensive to change once adapters and suites exist.

- **One Source port per Source kind.** Checkpoints are typed per kind (ADR 0002), and `github` and `gitlab` implement `ItsSource` and `CiSource` from one module (ADR 0001 amendment).
- **`core` pulls batches; an indexer never pushes.** `core` closes each sequence of batches, also when `core` stops before the end of the sequence, so an indexer frees its connection. This lets Cancellation stop at a checkpoint-safe boundary that `core` controls. `core` learns of a Cancellation from the answer of `RunRegistry` to an update of the run snapshot (ADR 0002, amendment "Blob content and Cancellation").
- **One atomic append port.** The store appends the Facts, the Commit stubs, the Blobs and the Checkpoint of a batch in one transaction, and writes each chunk of a Rebuild in a transaction of its own (ADR 0002, amendments "projections after the run" and "Blob content and Cancellation"). Separate ports for each would need a unit-of-work abstraction across ports.
- **Decision (Product Owner, 2026-12-07, issue #7): the Source ports and `FactLog` accept calls from several threads in parallel.** The Sources of an Indexing Run read in parallel ([`indexing.md`](./domains/indexing.md), section "Reading the Sources", rule 1). `core` therefore calls `VcsSource`, `ItsSource`, `CiSource` and `FactLog.append` for two Sources of one Indexing Run in parallel, each call on a thread of the `Executor` that `app` passes to `StartIndexingRunUseCase`. `core` never calls the ports for one Source from two threads in parallel. Undecided: whether `testConnection` accepts a call in parallel to another call for its Source, because the inbound port `TestSource` claims no Project; [`roadmap.md`](../project/roadmap.md), deferred decision "Connection test while an Indexing Run reads the Source", holds the question and the trigger that settles the question. `core` sends the updates of the run snapshot of one Indexing Run one after another, so `RunRegistry` never handles two updates of one Indexing Run in parallel. The contract suites of the four ports prove the parallel calls (section "The ports and their contract suites", column "The suite proves").
- **The run lock is one store operation.** `RunRegistry` begin checks and claims in a single call, with the Reset code that the function `ResetCode.of` of `core` derives, so two processes cannot both start an Indexing Run or a Rebuild on its own for one Project (ADR 0002, amendments "concept review" and "projections after the run").
- **The reads of the write path are on `FactLog`.** The latest Facts of a batch, the unresolved Links of a target key and the content of a Blob serve only an append or a Rebuild. The read-only store `arangodb` therefore implements no such read, and the Pseudonymization layer never wraps such a read.
- **Read ports batch by id.** GraphQL resolvers would otherwise cause N+1 queries, and loading by id stays implementable on both a relational and a graph store.
- **Lists return keys, not entities.** Every entity loads through the read ports that batch by id, so a store has one way to load an entity (section "Lists").
- **Mention finding is the port `MentionFinder`, which each ITS adapter implements.** Mention syntax is provider-specific (ADR 0002; `indexer/github/CONTEXT.md`), so `core` holds no Mention syntax. A new Provider changes only the list of Providers in `core` (ADR 0002, amendment "Provider list"). `core` calls `MentionFinder` on the stored text in each Rebuild, so a new ITS Source finds the Mentions in Commits that an earlier Indexing Run stored ([`links.md`](./domains/links.md), section "Mention").
- **Proposal (ADR 0006): Pseudonymization is a decorator of the read ports, not a port.** The Pseudonymization layer implements the read ports, so the `graphql` engine and the export need no second interface. The write ports never pass through the Pseudonymization layer (ADR 0006).
- **Call outcomes are values, not a port.** Throttled until a time, unauthorized and unavailable are `core` types that `indexer/http` produces (ADR 0001).
