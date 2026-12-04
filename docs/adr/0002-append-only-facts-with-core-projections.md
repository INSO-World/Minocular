---
status: accepted
---

# Append-only facts, with current state and links projected in core

Binocular records what happened to a Source as immutable Facts and never overwrites or deletes them in a run. Current state and Links are projections computed by `core` from those Facts, and the stores only store and map. This keeps the history that time-based analysis needs and gives both stores identical semantics.

## Decision

- **Facts are append-only.** A run never replaces or deletes stored data. A change appends a new Fact. A full run that no longer finds an item appends a "no longer present" Fact. Hard deletion (for example a takedown request) is a separate, explicit administrative operation, deferred until needed.
- **Facts are reported or observed.** A Fact the provider states carries the provider's timestamp. Where a provider does not expose a change, `core` derives an observed Fact by comparing against the last known state and marks it as observed, with its own timestamp.
- Changed on 2026-11-26 by the amendment "projections after the run" below, which writes the projections in the Rebuild at the end of each Indexing Run instead of in the transaction of each append: **Projections live in `core`.** Current state and Links are computed by `core` and persisted by the stores next to the Facts, in the same transaction as the append. They are rebuildable by replaying Facts. Query ports read the projections (replaced on 2026-11-12 by the amendment "reading Facts" below); write ports append Facts.
- **Stores contain no logic.** `infrastructure-*` modules only store, read and map to their concrete store. Appending a Fact is idempotent by Fact identity, and the contract tests in `core-testkit` verify this for every store.
- Changed on 2026-11-27 by the amendment "Provider list" below, so a new Provider adds one value in `core`: **Linking is rule-based and spans all Source kinds.** Link rules in `core` read Facts of any kind and produce Links, so a new kind of Link is a new rule. Linking is order-independent: either side may be indexed first. Each ITS provider supplies one small function that finds Mentions in text, so a new provider needs no change in `core`.
- **Checkpoints are typed values defined in `core`**, one shape per Source kind, so that interchangeable indexers can resume each other's work. Only `core` advances a Checkpoint, after the data it covers is loaded. For VCS a Ref's Checkpoint advances once the whole walk of that Ref is loaded, which keeps "everything reachable from a Checkpoint is stored" true, within the Project's Index window (ADR 0005).
- **Incremental runs are best effort, a full run is the repair.** Providers offer no complete change feed, so an incremental run cannot promise completeness. The Source status shows the last incremental and last full run. See `docs/research/provider-update-detection.md` for what GitHub and GitLab expose.

## Considered options

- **Mirror only the latest state.** Rejected: it loses history such as reopened issues and relabelling, which time-based analysis needs.
- **Append full snapshots on each observed change.** Rejected: changes between two runs are invisible, and it ignores the events providers already report.
- **Build projections in the store (SQL views or the ArangoDB equivalent).** Rejected: the semantics would be written twice and could drift between stores.
- **Prune what a full run no longer sees.** Rejected: it contradicts the append-only history and makes a failed full run dangerous.

## Consequences

- Storage only grows. Compaction and retention are deferred.
- Every Fact needs a stable identity so that re-processing a batch is safe. Settled on 2026-11-20 by the amendment "Fact identity" below.
- Presenting "nothing changed" honestly requires the run summary: "no changes" is valid only when items were examined; zero examined is a warning.
- The published portable database holds Facts and projections, so its schema becomes a public, versioned contract. Deferred: the deferred decision "Portable database file" of [`roadmap.md`](../project/roadmap.md) decides whether Binocular publishes a portable database; until then the Legacy export feeds the demo page.

## Amendment (2026-11-08, use-case round)

- Superseded on 2026-11-20 by the amendment "entity identity" below, for entities: **Facts belong to a Source.** The same commit seen in an origin and its fork is two Facts; entities are never merged across Sources (forks, mirrors). Cross-Source identity stays the deferred Person question.
- **Projection re-evaluation is passive.** When a run appends Facts, the Link and current-state rules re-run over what exists. Consistency across Source kinds is eventual and order-free; no component waits for or triggers another Source kind's indexing.
- Superseded on 2026-11-23 by the amendment "concept review" below: **At most one run is active against a store at a time.** The persisted run snapshot is the lock record. A starting process marks any run it finds still active as Interrupted; Checkpoints stay valid and the next run continues from them.

## Amendment (2026-11-11, Index window)

- **Runs append only, except a run started with a Reset code.** Changing a Project's Index window deletes the Project's Facts, projections, Checkpoints and run records and re-indexes; it never happens without the two-step confirmation of ADR 0005, in which a rejected run shows what would be deleted and a second run presents the Reset code. Takedown-style hard deletion of single items stays deferred. See ADR 0005.

## Amendment (2026-11-12, reading Facts)

- **Read ports read the projections and the Facts.** A read port returns the Facts of an entity in time order, batched by id. The export of the portable database file and every query over an entity's history therefore read Facts through the same read ports, and through the Pseudonymization layer of ADR 0006 where a Pseudonymization switch is on. The amendment replaces "Query ports read the projections" in the Decision "Projections live in `core`". Write ports still only append Facts.

## Amendment (2026-11-12, Account identity)

- **Undecided: whether Facts carry the identifying attributes of an Account or refer to the Account by key, and whether Binocular stores each Pseudonym.** The product team settles both questions in backlog item B13 of [`story-map.md`](../project/story-map.md). The Pseudonymization layer of ADR 0006 works with every answer.
- Superseded on 2026-11-20 by the amendment "entity identity" below: **Accounts are the exception to "entities are never merged across Sources".** An Account is scoped to a Provider instance, not to a Source, and every Source of that Provider instance shares the Account (`CONTEXT.md`, Account). Example: the GitHub user `alice` seen by the ITS Source of Project P and by the CI Source of Project Q is one Account.
- Changed on 2026-11-20 by the amendment "entity identity" below, which scopes every Account to one Project, so `Alice@Example.org` in Project P and `alice@example.org` in Project Q are two git Accounts: **git has one Provider instance per installation, and a git Account is keyed by the lower-cased email.** git stores no host in a commit, so every git Source of one installation belongs to the one Provider instance `git`. `core` lower-cases the author or committer email and uses the lower-cased email as the Account key; the name is an attribute of the Account, not part of the key. Example: `Alice@Example.org` in a repository of Project P and `alice@example.org` in a repository of Project Q are one git Account. GrimoireLab, Software Heritage and World of Code also scope a git identity to their whole store, and GitHub and GitLab link a commit to a user by its email; evidence and the rejected options (one Provider instance per Source, the remote host as Provider instance) are in [`git-account-scope.md`](../research/git-account-scope.md).

## Amendment (2026-11-20, shape of a Fact)

- **A Fact states one value of one attribute of one entity, from one point in time.** Example: the Fact `(Issue SHOP-123, status, "In Progress", from 2026-11-03T09:12Z)`, reported by entry `10023` of the Jira changelog of Source S in Indexing Run R7. A Link is a Fact whose value is another entity: `(Change Request !214, closes, Issue #12)`. The store therefore holds a temporal graph of entities and their attributes. [`docs/architecture/domains/recording.md`](../architecture/domains/recording.md), section "The fields of a Fact", owns the fields of a Fact.
- **A Fact records what the Source states, not what one use case needs.** A new use case, or a team that uses its ITS differently, reads the stored Facts in a new projection or a new derived value, and needs no new kind of Fact.
- **Rejected: one typed event per kind of change, for example `IssueStatusChanged`.** Every new kind of change, such as a Jira custom field, the history of an assignee or a typed Link between two Issues, would need a new type in `core`, and every team that uses an ITS differently would need a decorator or a module of its own.
- Changed on 2026-11-26 by the amendment "reading" below, for the read port of the Facts of an entity: **Binocular stores every Provider attribute and interprets only Canonical attributes.** An Indexing Run stores every Provider attribute of each item that the Indexing Run reads; projections, derived values and queries read only Canonical attributes, which Attribute mappings yield (`CONTEXT.md`). Rejected: a closed catalogue that stores only mapped fields, because a field that nobody mapped on the day of a run is lost and needs a full Indexing Run once someone maps the field.
- **Rejected: snapshots per entity**, for the reason that the considered option "Append full snapshots on each observed change" above gives.

## Amendment (2026-11-20, Fact identity)

- **The Fact identity is seven fields: the Source, the key of the entity, the attribute, the value, the point in time from which the value holds, Reported or observed, and the Provider's own id of the statement.** The decision settles the consequence "Every Fact needs a stable identity" above. The store appends a Fact only when the store holds no Fact with the same Fact identity. The Indexing Run is lineage, not identity: a second Indexing Run that reads Jira changelog entry `10023` again appends nothing. [`docs/architecture/domains/recording.md`](../architecture/domains/recording.md), section "Fact identity", owns the scenarios.
- **Rejected: a Fact identity without the Provider's own id of the statement.** Two Jira changelog entries, `10050` by a Jira automation and `10051` by the user `alice`, that set `SHOP-123` to "Done" in the same second would merge into one Fact, and the store would lose who set the status, which use case TL4 of [`use-cases.md`](../architecture/use-cases.md) may read.
- **Rejected: the Indexing Run in the Fact identity.** Every Indexing Run would append a copy of every Fact that the Indexing Run reads again.

## Amendment (2026-11-20, absence)

- **Absence is a value.** A cleared attribute is a Fact with the absent value ∅, which is not the empty string. An item that the Source no longer holds gets a Fact of the attribute `present` with the value `no`; `core` derives the Fact at the end of a full Indexing Run by comparing the items stored as present inside the Index window with the items the full Indexing Run read. The decision settles the "no longer present" Fact of the decision "Facts are append-only" above. [`docs/architecture/domains/recording.md`](../architecture/domains/recording.md), section "A cleared attribute and an item that the Source no longer holds", owns the rules and the scenarios.
- **Rejected: a retraction Fact that points at an earlier Fact**, because a retraction needs an id for each Fact and Facts about Facts.

## Amendment (2026-11-20, entity identity)

Extended on 2026-11-27 by [ADR 0008](./0008-entity-classes-and-the-iid.md): the key of each kind of entity is the nested type `Key` of the class of the entity, and every entity has an iid in addition to its key.

- **Every entity belongs to exactly one Project, and every Fact belongs to the Project of its entity.** Two Projects that each declare a Source at one repository hold two separate entities for each item of the repository. Example: Project P and Project Q each hold their own Commit `abc123`. Analysis across Projects happens outside Binocular, by hand, until backlog item B17 of [`story-map.md`](../project/story-map.md) gets a release.
- **Inside one Project, an entity is identified by the key that its Provider gives the item, and each Fact keeps the Source that recorded the Fact.** Example: the origin `github.com/INSO-World/Binocular` and the fork `github.com/alice/Binocular` are two VCS Sources of Project P, and both hold `abc123`; P holds one Commit `abc123` with the Facts of both VCS Sources. [`docs/architecture/domain-model.md`](../architecture/domain-model.md) owns the key of each kind of entity.
- **For VCS, the position of each selected Ref is an Observed fact, and reachability is a projection.** A full Indexing Run records no "no longer present" Fact for a Commit; `core` computes from the latest Ref Facts whether a Commit is a Reachable Commit (`CONTEXT.md`). Rejected: a "no longer present" Fact on a Commit, because a Commit that no selected Ref reaches can become reachable again, and the run would record a Fact for every Commit in every run.
- **An Account belongs to one Project.** The git author `alice@example.org` in Project P and in Project Q is two Accounts. A Reset of P therefore deletes the Accounts of P ([ADR 0005](./0005-index-window-and-reset.md)). The Pseudonym of an Account stays the same in every Project, because `core` derives the Pseudonym from the Provider instance, the key of the identity and the Pseudonymization key ([ADR 0006](./0006-pseudonymization-layer.md)).
- **Only an Account holds the Identifying attributes of a user of an ITS Source or a CI Source; a Commit keeps its git author as written.** Every field of an ITS item or a CI item that names a user becomes a Link to an Account. git enforces no identity, so a Commit holds the author name, the author email, the committer name and the committer email as written, and `core` derives each git Account by the Author matching strategy (`CONTEXT.md`); the first Author matching strategy uses the lower-cased email of the amendment "Account identity". The decision settles backlog item B13 of [`story-map.md`](../project/story-map.md) for where the Identifying attributes live. Rejected for git: a git Account stated at indexing time, because a later Author matching strategy, such as one that joins two emails of one author, would then need a new Indexing Run instead of a rebuild of the projection.
- **Rejected: one entity per Source.** The Commit `abc123` of an origin and a fork would count twice in the contribution shares of [`data-needs.md`](../architecture/data-needs.md), and a Change Request that contains `abc123` would have to choose one of two Commits.
- **Rejected: entities shared by every Project.** A Reset of P could not delete a Fact that Project Q still reads, and the token of P could feed data into Q that the Operator of Q may not read.

## Amendment (2026-11-21, diff hunks)

- **The diff hunks are a projection, not a Fact.** git states the old Blob and the new Blob of each File change, and `core` computes the diff hunks from the two Blobs with the diff algorithm that the Operator configures, through the port `DiffEngine` that `indexer/git/gix` implements. A switch of the diff algorithm rebuilds the diff hunks and the Ownership without an Indexing Run. [`docs/architecture/domains/vcs.md`](../architecture/domains/vcs.md), section "Commit, File, File change and Blob", point 5, owns the rule.
- **Rejected: the diff hunks as Facts of each diff algorithm**, the earlier Proposal of constraint C12 of [`vision.md`](../project/vision.md), because a switch of the diff algorithm would need a VCS Indexing Run, and a Fact would hold a value that Binocular computes, not a value that the Source states.

## Amendment (2026-11-21, Mentions)

- **A Mention is not a Fact; `core` finds the Mentions in the stored text whenever `core` rebuilds the Links.** The decision "Linking is rule-based and spans all Source kinds" above stays; the mention-finding function of each ITS Provider becomes the port `MentionFinder`, which `core` calls on rebuild instead of the adapter calling the function at index time. A Mention in the syntax of an ITS Source that the Project gains later, such as "SHOP-123" in a Commit stored before the Jira ITS Source, yields its Link without a VCS Indexing Run. [`docs/architecture/domains/links.md`](../architecture/domains/links.md), section "Mention", owns the scenarios.
- **Rejected: Mentions as Facts that the adapter finds at index time**, because git states the message and not the Mention.

## Amendment (2026-11-24, overlap of incremental runs)

- **An incremental run reads again from before its Checkpoint.** Decision (review meeting, 2026-11-24): an incremental run of an ITS Source or a CI Source starts reading at a time before the time of its Checkpoint, so that an item that the Provider changed while the previous run read the Source is not missed. The Facts that the overlap reads a second time are not stored twice, because appending a Fact is idempotent by Fact identity (amendment "Fact identity" above). This amendment refines the decision "Incremental runs are best effort, a full run is the repair" above, following §1.4 of `docs/research/provider-update-detection.md`. Decided (Product Owner, 2026-12-02): the overlap is 10 minutes for an ITS Source and a GitLab CI Source; a GitHub CI Source reads again every Pipeline Run that is not completed or that is younger than 30 days, instead of a time overlap. Incremental runs belong to v1.0 ([`vision.md`](../project/vision.md), constraint C2; [`roadmap.md`](../project/roadmap.md), the decision of 2026-12-02 in the section "After v1.0, release undecided").

## Amendment (2026-11-23, concept review)

The decisions below come from the walk-through of [`2026-11-23-concept-review.md`](../review/2026-11-23-concept-review.md), section "Decisions taken in the review walk-through"; each bullet names the number of its decision there.

- **At most one Indexing Run is active per Project, and the active Indexing Run holds a Run lease** (decisions 1a and 1b). An Indexing Run of Project P and an Indexing Run of Project Q may be active concurrently. The active Indexing Run renews its Run lease (`CONTEXT.md`, Run lease), and `RunRegistry` marks an Indexing Run as Interrupted only when the Run lease of the Indexing Run has expired. The bullet replaces the bullet "At most one run is active against a store at a time" of the amendment of 2026-11-08. Example: Indexing Run R7 of Project P runs inside `serve`; a cron job starts `index` for Project Q, and `RunRegistry` starts R8 of Q while R7 stays active; a second `index` for P gets `AlreadyActive` with the id R7, and R7 stays active.
- **The Fact identity holds a digest of the value, not the value** (decision 3b). `core` computes the SHA-256 of the canonical encoding of the value, so the `sql` store and the `arangodb` store derive one Fact identity for one Fact; the store keeps the value next to the digest. The Fact identity is the Source, the key of the entity, the attribute, the value digest, the point in time from which the value holds, Reported or observed, and the Provider's own id of the statement. The bullet changes the amendment "Fact identity" above. Decided (Product Owner, 2026-12-02): the canonical encoding of the six value types is the table in [`recording.md`](../architecture/domains/recording.md), section "Encoding a value for its digest".
- **A Fact has no record time** (decision 3a). The Facts that the store held at a point in time T are the Facts whose Indexing Run (field 8 of a Fact) started at or before T.
- **`core` orders the Facts of one attribute by their point in time** (decision 2a). [`recording.md`](../architecture/domains/recording.md), section "Current state", owns the rule.
- **`FactLog` reads the latest Facts on the write path** (decision 4b), so that `core` derives an Observed fact only when the value differs from the latest known value ([`ports.md`](../architecture/ports.md), row `FactLog`).
- **A rebuild of the projections is an inbound use case** (decisions 6a and 6b): `RebuildProjections` in [`use-cases.md`](../architecture/use-cases.md), section "Inbound use cases", orchestrated in the domain area `indexing`.

## Amendment (2026-11-26, projections after the run)

Decision (Product Owner, 2026-11-26). [`indexing.md`](../architecture/domains/indexing.md), section "Rebuild", owns the rules and the scenarios.

- **An Indexing Run appends only Facts and Checkpoints, and ends with a Rebuild.** Each batch appends its Facts and its Checkpoint in one transaction. The last step of each Indexing Run is a Rebuild (`CONTEXT.md`, Rebuild) of the entities that the Facts of the Indexing Run touched, in the way that SQL refreshes a materialized view. The bullet changes the decision "Projections live in `core`" above. Example: Indexing Run R7 of Project P appends 40 batches of Facts of the VCS Source V; the Current state, the Links and the Ownership of P include the Facts of R7 only after the Rebuild of R7 completes.
- **One code path computes the projections.** The Rebuild at the end of an Indexing Run and the Rebuild that `RebuildProjections` starts on its own run one code path of `core`; the two Rebuilds differ only in the set of entities that each Rebuild recomputes.
- **The Rebuild marker records which Facts the projections include** (`CONTEXT.md`, Rebuild marker). An Indexing Run whose Rebuild does not complete leaves its Facts to the next Rebuild.
- **A Rebuild writes the projections in chunks, each chunk in a transaction of its own.** SQLite allows one writer at a time. One transaction over a Rebuild of 30 min would therefore block the renewal of the Run lease and the update of the run snapshot, and the next start of an Indexing Run would mark the live Indexing Run as Interrupted. Consequence: while a Rebuild runs, a query may read projections from before the Rebuild next to projections from the Rebuild.
- **Rejected: the projections in the transaction of each batch**, the decision of 2026-11-21 in [`domain-model.md`](../architecture/domain-model.md), section "Consistency boundaries". Two code paths would compute the projections, one for each batch and one for the rebuild after a change of the configuration, and invariant 13 would have to prove that the two code paths agree.
- **Rejected: one transaction for a whole Rebuild**, for the reason that the bullet "A Rebuild writes the projections in chunks" gives.
- Consequence: a query reads the data of an Indexing Run only after the Rebuild of the Indexing Run completes. The Legacy mount of v1.0 shows the data as of the latest completed Rebuild.

## Amendment (2026-11-26, reading)

Decision (Product Owner, 2026-11-26), from decisions 4a and 9 of [`2026-11-23-concept-review.md`](../review/2026-11-23-concept-review.md):

- **Lists return the keys of entities, page by page** (decision 4a). A list filters the entities of one kind of one Project by the points in time of their Facts and by one Link, and the caller loads the entities through the read ports that batch by id. [`ports.md`](../architecture/ports.md), section "Lists", owns the rules.
- **The read port of the Facts of an entity returns every Fact, with the Provider attributes** (decision 9). Projections, derived values and the filters of a query read only Canonical attributes ([`recording.md`](../architecture/domains/recording.md), invariant 15). The bullet changes the bullet "Binocular stores every Provider attribute and interprets only Canonical attributes" of the amendment "shape of a Fact" above. Reason: use case RE1, the export and the System Notes of the Legacy mount read Provider attributes, and the rule of [ADR 0006](./0006-pseudonymization-layer.md), amendment "unmapped Provider attributes", protects only a Provider attribute that a read port returns.

## Amendment (2026-11-27, Provider list)

Decision (2026-11-27, review of the skeleton of `core`):

- **`core` lists every Provider in the type `Provider`.** `Provider` is an enum with the values git, GitHub and GitLab. A new Provider adds one value to `Provider` and one module in `indexer/`. The Mention syntax and every other rule of one Provider stay in the indexer module of the Provider. The bullet changes the clause "a new provider needs no change in `core`" of the decision "Linking is rule-based and spans all Source kinds" above. A Provider that is still a Proposal, such as Jira (goal G18 of [`vision.md`](../project/vision.md)), gets a value with the feature that adds the Provider.
- **Rejected: a Provider as free text**, such as the text `gitlab`. A misspelled text would create a second Provider instance and therefore a second Account for one person. The compiler rejects a misspelled value of an enum.

## Amendment (2026-11-27, Blob content and Cancellation)

Decision (Product Owner, 2026-11-27). [`ports.md`](../architecture/ports.md), rows `VcsSource`, `FactLog` and `RunRegistry`, owns the operations.

- **Each batch of a walk of `VcsSource` carries Blob content.** A batch holds, once for each hash, the content of every Blob that a File change of a Commit of the batch names as the old or the new content. `FactLog` appends the Facts, the Commit stubs ([`indexing.md`](../architecture/domains/indexing.md), invariant 17), the Blobs and the Checkpoint of the batch in one transaction, so the store never holds a File change without the Blobs of the File change. The store keeps each Blob once per Project ([`vcs.md`](../architecture/domains/vcs.md), point 4). The bullet changes the bullet "An Indexing Run appends only Facts and Checkpoints" of the amendment "projections after the run": an Indexing Run appends Facts, Commit stubs, Blobs and Checkpoints. Example: Commit `c2` changes `src/Main.kt` from Blob `9f2e41` to Blob `b71c03`; the batch with the Facts of `c2` carries the content of `9f2e41` and of `b71c03`, also when the store already holds `9f2e41`.
- **Rejected: a batch with hashes only**, followed by a second read of the missing content, because the walk would need two more operations: one operation that names the Blobs that the store lacks, and one operation of `VcsSource` that reads a Blob by hash. Consequence of the decision: `VcsSource` sends the content of a Blob again when a later batch names the Blob.
- **Rejected: a storage port of its own for the Blobs**, which `core` would call before the append of the batch, because every caller and every store would then have to keep the order of two calls.
- **`core` reads the content of a Blob through `FactLog`.** In the planned releases only a Rebuild reads Blob content, to compute the diff hunks. The read-only store `arangodb` implements no read of Blob content, and the Pseudonymization layer wraps no read of Blob content.
- **Rejected: a read port for the Blobs**, because a read port would hand file content to every consumer of the read ports.
- **A Cancellation reaches an Indexing Run through `RunRegistry`.** `CancelIndexingRun` records the Cancellation in the store, and the answer to each update of the run snapshot tells `core` whether a Cancellation is recorded. A process other than the process of the Indexing Run can therefore cancel the Indexing Run. Example: process A runs Indexing Run R7 of Project P, and process B calls `CancelIndexingRun(R7)` and receives `Cancelling`. Process A appends the next batch, updates the run snapshot, learns of the Cancellation, stops R7 and finishes R7 as Cancelled.
- **Rejected: a separate query for a Cancellation**, because `core` already updates the run snapshot after each batch and each chunk, so the query would add a store call for each batch and each chunk.
- **`RunRegistry` answers `NotActive` for an Indexing Run whose Run lease has expired**, also before `RunRegistry` marks the Indexing Run as Interrupted, because an Indexing Run whose Run lease has expired counts as dead (`CONTEXT.md`, Run lease).

## Amendment (2026-11-30, lost Run lease)

Decision (Product Owner, 2026-11-30). [`ports.md`](../architecture/ports.md), rows `FactLog` and `RunRegistry`, owns the operations.

- **Only the active Indexing Run of a Project appends.** `FactLog` checks in the transaction of the append that the Indexing Run is the active Indexing Run of its Project, and throws when a later begin has marked the Indexing Run as Interrupted. The check reads no clock: while no later begin has happened, an append after the end of the Run lease harms no other Indexing Run. Example: the process of Indexing Run R7 sleeps for 10 min, and Indexing Run R8 begins and marks R7 as Interrupted. R7 wakes up and appends its batch; `FactLog` throws, and the store keeps the Checkpoint of R8. `RunRegistry` also throws when R7 finishes.
- **The write of a chunk of a Rebuild has the check of the append.** Example: Indexing Run R7 sleeps between two chunks of its Rebuild, Indexing Run R8 begins, and the Rebuild of R8 moves the Rebuild marker to R8. R7 wakes up and writes its next chunk; `FactLog` throws, and the Rebuild marker stays R8.
- **Known limit: a Cancellation can miss a live Indexing Run.** Between the end of the Run lease of an Indexing Run and the next update of its run snapshot, `RunRegistry` answers `NotActive` to a Cancellation, although the Indexing Run continues when no later begin has happened. The next update of the run snapshot renews the Run lease, and `RunRegistry` then records a Cancellation again.
- **The answer to an update of the run snapshot also tells `core` that the Run lease is lost.** `core` then stops the Indexing Run or the Rebuild on its own, appends nothing more and finishes nothing. The bullet extends the bullet "A Cancellation reaches an Indexing Run through `RunRegistry`" of the amendment "Blob content and Cancellation" above.
- **`core` closes each sequence of batches of a Source port**, also after a Cancellation, so that the adapter frees its connection.

## Amendment (2026-11-30, git author without an email)

Decision (Product Owner, 2026-11-30). The amendment extends the amendment "Account identity" above.

- **Every author that git states has a git Account.** An author with an email has the lower-cased email as the key. An author with a name and no email has the lower-cased identity as git writes the identity, such as `alice <>` for `Alice <>`. An author without a name and an email has the key `<>`, one Account for each Project. `Commit.author` is null only while no Source of the Project states an author of the Commit.
- **The three forms never collide**, because git allows neither `<` nor `>` in a name or an email ([`git-fast-import`](https://git-scm.com/docs/git-fast-import), `committer`).
- **The case is real.** git 2.50.1 accepts `git commit --author='Alice <>'`, and `git fsck` reports nothing for an author line `Alice <>` or ` <>`. One of the 24,954 Commits of `vim/vim` on 2026-11-30 has the author `altermo <>`.
- **Rejected: no Account for an author without an email.** The Commit would be missing in every contribution share and in the Ownership, and the author name would have no key from which `core` derives a Pseudonym ([ADR 0006](./0006-pseudonymization-layer.md)).
- **Rejected: one Account for each such Commit.** Every list of contributors would show one entry for each Commit. Consequence of the decision: two persons who both commit as `root <>` are one git Account.
- A placeholder email, such as `none` or `root@localhost`, stays an email; Person merging owns the placeholder emails ([`git-account-scope.md`](../research/git-account-scope.md), section "Recommendation").
