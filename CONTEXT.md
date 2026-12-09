# Binocular

Binocular mirrors software-engineering data (version control, issue tracking and CI) from external systems into a store, so that the history of a software project can be analysed over time. This file is the shared domain language; terms specific to one external system live in that adapter module's own `CONTEXT.md` and map to the terms here.

## Language

### Subject

**Project**:
The unit of analysis a user declares locally: a non-empty set of Sources, together with the Ref selection over them, that the user asserts describe one body of software work. Providers *contain* things; a Project *binds* them — it is never a provider's "project" (see the adapter `CONTEXT.md` files for how provider containers map). Every entity belongs to exactly one Project, and every Fact belongs to the Project of its entity. A Project is identified by its Project id, the key that the Operator gives the Project in the Project configuration, such as `binocular` (`docs/architecture/implementation/README.md`, section "Configuration properties"). Binocular generates no Project id: `ProjectCatalog` reads each Project from the Project configuration, so the Project and its Project id exist before the first Indexing Run of the Project. Example: the Operator declares the Project `binocular` and starts `binocular index --project binocular`; a start with the Project id `shop`, which the Project configuration does not declare, returns `UnknownProject` (`docs/architecture/use-cases.md`, row "Start an Indexing Run").
_Avoid_: Repository, workspace

**Source**:
One concrete external system of one Source kind that exactly one Project reads from, identified by its Source id. The Source id is the key that the Operator gives the Source in the Project configuration, such as `backend-git`; a change of the URL of the Source keeps the Source id (`docs/architecture/domains/project.md`, section "The key of a Source").
_Avoid_: Connector, datasource

**Source kind**:
The role a Source plays: VCS (version control), ITS (issue tracking) or CI (continuous integration). Proposal: a fourth Source kind, QA (code quality), holds the analyses of a code-quality tool such as Sonar; `docs/project/vision.md`, goal G16, owns the proposal.
_Avoid_: Type, category, aspect

**Provider**:
The sort of external system a Source talks to, for example git, GitHub, GitLab or Jira.
_Avoid_: Vendor, platform

**Provider instance**:
One Provider at one host. gitlab.com and a self-hosted GitLab at `gitlab.example.org` are two Provider instances. git has no host: every git Source of one installation belongs to the one Provider instance `git` (ADR 0002, amendment "Account identity").

**Ref**:
A named, movable pointer to a Commit: a Branch or a Tag.
_Avoid_: Branch (when Tags are included)

**Branch**:
A Ref that git holds below `refs/heads/`, such as `main`.

**Tag**:
A Ref that git holds below `refs/tags/`, such as `v1`. The Branch `v1` and the Tag `v1` of one Source are two Refs.

**Ref selection**:
The set of Refs of a VCS Source that a Project chooses to track.

**Reachable Commit**:
A Commit that a Ref of the Ref selection points at, or a parent, a parent of a parent and so on, of such a Commit, as the latest Facts about the Refs state. A Commit that no Ref of the Ref selection reaches stays a Commit of the Project.
_Avoid_: Live commit, present commit

### Indexing

**Indexing Run**:
One execution that reads new information from the Sources of a selection of one Project's Source kinds, records the new information, and ends with a Rebuild of the entities that its Facts touched. `core` starts the Sources of an Indexing Run in a fixed order, and the Sources then read in parallel (`docs/architecture/domains/indexing.md`, section "Reading the Sources"). At most one Indexing Run or Rebuild on its own is active per Project at a time, and the active Indexing Run or Rebuild on its own holds a Run lease (ADR 0002, amendments "concept review" and "projections after the run").
_Avoid_: Sync, job, import, mining run

**Run mode**:
Either full or incremental, always within the Project's Index window. A full run re-reads the whole window of a Source and records what is no longer present inside it; an incremental run reads only what changed since the Source's Checkpoint and cannot see deletions; for a VCS Source, an incremental run sees a force-pushed Ref as a new position of the Ref (`docs/architecture/domains/vcs.md`, section "Ref and Reachable Commit"). Until a Source is Indexed, a run reads it from its Checkpoints (or the window start) whatever the mode.
_Avoid_: Sync type

**Index window**:
The date range a Project's indexed data covers: a start with an optional end, or all history. A run that starts while no Source of the Project holds a Fact or a Checkpoint stores the requested Index window with the whole Project. Once any Source holds a Fact or a Checkpoint, the stored Index window binds every run, and changing the stored Index window requires a Reset (ADR 0005).
_Avoid_: Mining dates, time frame, scope

**Reset**:
The deletion of all of a Project's indexed data and run records, in every Source kind, followed by a run for the new Index window. A Reset deletes the Accounts of the Project together with the rest of the Project's data (ADR 0005). A Reset happens only in two steps: a run with a different window is rejected and shows what would be deleted, and a second run presents the Reset code from that rejection.
_Avoid_: Wipe, purge, reindex (as domain terms)

**Reset code**:
The code a rejected run returns, tied to the Project, the stored and the requested window and the Project's latest run. Presenting it in a second run confirms the Reset. A code issued before the Project's latest run id changed is rejected.

**Source state**:
Where a Source stands for the Project's Index window: Not indexed (nothing stored), Incomplete (data stored, but no run has completed the Source) or Indexed (a run read it completely).
_Avoid_: Sync status

**As-of time**:
For an Indexed Source, the start of the latest run that completed it. The data is complete as of that time; changes during the run are best effort.

**Checkpoint**:
The recorded position up to which a Source, or for a VCS Source each Ref, has been read, and from which the next incremental run continues.
_Avoid_: Cursor, watermark, offset

**Walk**:
The traversal of one Ref of a VCS Source from the Commit that the Ref points at, back through the parent Commits, to the Checkpoint of the Ref or to the Commits that have no parent. `core` pulls the Commits of a Walk in batches, and the Checkpoint of the Ref advances only after the whole Walk is stored (`docs/architecture/domains/indexing.md`, invariant 6).
_Avoid_: Traversal, crawl

**Cancellation**:
A request to stop an active Indexing Run. The run stops at the next checkpoint-safe boundary and its Run summary records the Cancellation. A cancelled Indexing Run skips its Rebuild, or stops its Rebuild between two chunks, and the next Rebuild covers the Facts that the cancelled Indexing Run appended (`docs/architecture/domains/indexing.md`, section "Rebuild").
_Avoid_: Abort, kill, interrupt

**Interruption**:
The unrequested end of an Indexing Run, or of a Rebuild on its own, whose process died, and of an Indexing Run whose coroutine is cancelled (`docs/adr/0007-error-model.md`, amendment of 2026-12-09). `RunRegistry` marks an active Indexing Run or Rebuild on its own as Interrupted when its Run lease has expired, and never marks an Indexing Run or a Rebuild whose Run lease holds; the Checkpoints stay valid, the next Indexing Run continues from the Checkpoints, and the next Rebuild covers the Facts after the Rebuild marker.
_Avoid_: Crash, zombie, orphan (as domain terms)

**Run lease**:
The point in time until which an active Indexing Run, or an active Rebuild on its own, claims its Project. Decision (Product Owner, 2026-12-07, issue #7): the Indexing Run or the Rebuild on its own renews its Run lease every 30 s, each time until 2 min after the renewal. Undecided: whether 30 s and 2 min fit real runs. `core` renews the Run lease when it updates the run snapshot after a batch or a chunk (`docs/architecture/indexing-run.md`), so a batch or a chunk that takes longer than 90 s can let the Run lease expire while the run still reads or rebuilds. An evaluation settles the question before the release v1.0: it measures the longest batch and the longest chunk on the repository of the benchmark of 2026-11 (`docs/project/vision.md`, goal G13) and on one GitHub ITS Source and one GitLab ITS Source. Then the Product Owner keeps or changes 30 s and 2 min. An Indexing Run or a Rebuild on its own whose Run lease has expired counts as dead, and the next start of an Indexing Run or of a Rebuild on its own of the Project marks the dead Indexing Run or Rebuild as Interrupted (ADR 0002, amendments "concept review" and "projections after the run").
_Avoid_: Heartbeat, lock timeout

**Run summary**:
The per-Source account of what a run examined and recorded, including an explicit "no changes" outcome and any warnings. "No changes" is only valid when items were examined and the run recorded no Fact of the Source, and "changes" is only valid when the run recorded at least one Fact of the Source. The Run summary names each Source at most once. A Source whose closed Index window was already read is reported as "window closed". The Run summary names the Source kinds the run did not read, and states whether the Rebuild of the run completed, that is, whether the projections include the Facts of the run. The Run summary of a failed run also states the reason of the failure (`docs/adr/0007-error-model.md`, row 3). The Run summary also holds, per Source, the skipped items (each a `SkippedItem` with the kind, the Provider id and the `SkipReason`), the totals (the Provider total, the stored count, the skipped count and their difference) and the token user of the run (decision of 2026-12-02, goal G4). `core` logs nothing itself, so the CLI writes each skipped item from the Run summary to the log output.
_Avoid_: Log, report

**Rebuild**:
The step in which `core` recomputes the projections of one Project from the stored Facts, without reading a Provider. Each Indexing Run ends with a Rebuild of the entities that its Facts touched. `RebuildProjections` starts a Rebuild on its own, for example after a change of the diff algorithm. A Rebuild writes the projections in chunks and moves the Rebuild marker when the Rebuild completes (`docs/architecture/domains/indexing.md`, section "Rebuild").
_Avoid_: Refresh, reindex, materialization

**Rebuild marker**:
The latest Indexing Run of a Project whose Facts the projections of the Project include. Only a Rebuild that completes moves the Rebuild marker. The Rebuild marker belongs to the projections of the Project, so a Reset deletes the Rebuild marker with the projections.
_Avoid_: Watermark, refresh point

### Recording

**Fact**:
An immutable statement, recorded from one Source, that one attribute of one entity has one value from one point in time. A Link is a Fact whose value is another entity. A Fact records what the Source states, not what one use case needs. Once recorded, a Fact is never changed or removed.
_Avoid_: Record, entry, version

**Provider attribute**:
A field of an item as one Provider names the field, such as `customfield_10016` of one Jira instance. Binocular stores every Provider attribute of every item that an Indexing Run reads, as the Provider returns the value.
_Avoid_: Raw field, custom field (a Jira term)

**Canonical attribute**:
An attribute that the domain model names and defines for one kind of entity, such as the status, the title or the assignee of an Issue. Projections, derived values and the filters of a query read only Canonical attributes; the read port of the Facts of an entity also returns the Provider attributes (`docs/architecture/domains/recording.md`, invariant 15).
_Avoid_: Standard field, core field

**Attribute mapping**:
The rule that a Provider attribute yields a Canonical attribute, such as `customfield_10016` of the Jira Source S yields the Story Points of an Issue. Binocular ships the Attribute mappings that hold for every instance of a Provider, and the Operator adds the Attribute mappings of one Source.
_Avoid_: Field mapping, translation

**Reported fact**:
A Fact the provider states itself, carrying the provider's own timestamp.

**Observed fact**:
A Fact derived by comparing what is seen now with what was known before, carrying the time it was observed.

**Current state**:
What an entity looks like now, derived from its Facts and rebuildable at any time. The value of one attribute of one entity from one Source at a point in time T is the value of the latest Fact whose point in time lies at or before T; `core` orders the Facts by their point in time, never by the order in which the store appended them (`docs/architecture/domains/recording.md`, section "Current state").
_Avoid_: Snapshot, latest version

**Ownership**:
For one Commit and one file, the Commit and the Account of its author that last changed each range of lines of the file, as `git blame -p` reports the ranges at that Commit. `core` computes the Ownership as a projection from the diff hunks, which `core` in turn computes from the stored Blobs of each File change with the diff algorithm that the Operator configures: `histogram` (the default) or `myers`. `core` stores the Ownership for each File change only; the Ownership of a file that a Commit C does not change is the Ownership of the latest File change of the file at or before C. The Ownership is never a Fact (`docs/project/vision.md`, constraint C12).
_Avoid_: Blame (the git command), authorship

**Truncated history**:
The mark on an entity whose history begins before the Project's Index window, so its earliest Facts, such as its creation, are deliberately not recorded.

**Baseline fact**:
An Observed fact that an entity with Truncated history gets for each of its attributes number, title, author and state, as seen at the time it was observed. A Baseline fact claims nothing about earlier times, and Baseline facts are the only Facts not bound by the Index window. `core` orders a Baseline fact by its own point in time, as every Fact (Current state).

**Mention**:
Text inside a commit message, Issue or Note that points at another entity, such as "#12". `core` finds the Mentions in the stored text whenever `core` rebuilds the Links; a Mention is never a Fact. A Mention yields a Link of the Link type `mentions`, which keeps the keyword in front of the Mention, such as `fixes` (`docs/architecture/domains/links.md`, section "Mention").
Proposal (`docs/project/vision.md`, goal G18): `core` resolves a Mention of the form `#<number>`, such as "#12", to the GitHub or GitLab ITS Source of the Project, and a Mention of the form `<Jira project key>-<number>`, such as "SHOP-123", to the Jira ITS Source whose Jira project key is `SHOP`. Undecided: how `core` resolves `#<number>` in a Project with two GitHub or GitLab ITS Sources; the first such Project settles the rule.
_Avoid_: Reference

**Link**:
A relation between two entities, possibly of different Source kinds, such as an Issue and a Commit. A Link is either reported by the provider or derived by `core`, for example from a Mention or from the File changes of a Commit, and records which. A Link has a Link type and may point at an External reference.
_Avoid_: Relation, reference

**Link type**:
The kind of a Link, such as closes, contains or blocks. Binocular stores the link type that the Provider names, such as `jira:Blocks`, and interprets the link type through an Attribute mapping.
_Avoid_: Relation type, edge label

**External reference**:
The target of a Link that no Source of the Project holds, identified by the URL that the Provider gives. `core` resolves an External reference to an entity once a Source of the Project holds the target.
_Avoid_: Remote link (a Jira term), external link, dangling link

### Entities

**Iid**:
The id of one entity or one Project in Binocular, unique across every Project. The Commit `abc123` of Project P and the Commit `abc123` of Project Q have two iids, and the key `abc123` of each Commit is unique only inside its Project. `core` derives the iid from the Project id, the kind of the entity and the key of the entity. The first 48 bits of the iid of an entity are the Project prefix, the first 48 bits of the iid of its Project (`docs/adr/0008-entity-classes-and-the-iid.md`, decision 4).
_Avoid_: id, GitLab `iid` (the number of an Issue or a Merge Request inside one GitLab project), entity UUID

**Commit**:
An immutable snapshot of a repository's contents with its author, message and parent Commits, identified by its hash.

**File**:
One path in one VCS Source, such as `src/Main.kt` of the VCS Source `binocular-backend`. A File has a Link to every Commit whose File changes name the path. A rename joins two Files, `src/App.kt` and `src/Main.kt`, by a Link that `core` derives from a File change.
_Avoid_: Path (the attribute), document

**File change**:
What one Commit changes in one File, between a source Commit and a target Commit: the source Commit, the target Commit, the old path, the new path, the kind of change (added, modified, deleted or renamed), and the Blobs of the old and the new content. The source Commit is absent when git compares the target Commit with the empty tree. `core` computes the diff hunks of a File change from the two Blobs with the configured diff algorithm.
_Avoid_: Changed file, diff (the git command)

**Blob**:
The content of a file at one or more Commits, identified by the hash that git computes from the content.
_Avoid_: File content, file version

**Account**:
An identity of one Provider instance inside one Project. Examples are a git author identified by the lower-cased email, or without an email by the lower-cased name, a GitHub user and a GitLab user. `Alice@Example.org` and `alice@example.org` in two repositories of Project P are one git Account of P; `alice@example.org` in Project Q is a second git Account, which belongs to Q. Accounts are not merged across Provider instances or across Projects, and a git author using two emails is two Accounts. An ITS Source and a CI Source state their Accounts; `core` derives every git Account from the Commits by the Author matching strategy.
_Avoid_: User, Person (a merged identity across Providers; deliberately not modelled yet)

**Author matching strategy**:
The rule by which `core` links the author name and the author email of a Commit to a git Account. The first Author matching strategy links a Commit to the git Account whose key is the lower-cased author email, or the key of an author without an email (`docs/architecture/domains/accounts.md`, point 3).
_Avoid_: Identity merging, deduplication, Person matching

**Reader**:
A person or agent host authenticated to Binocular itself, allowed to use the query surface. A Reader is configuration, never indexed data, and is distinct from an Account.
_Avoid_: User (see Account), consumer, login (the act, not the actor)

**Deployment profile**:
Proposal: the way one installation of Binocular is run, either the Server profile or the Local profile (constraint C7 of `docs/project/vision.md`).
_Avoid_: Mode, edition, flavour

**Server profile**:
Proposal: the Deployment profile in which one installation serves one organisation with any number of Projects, run by an Operator on a host of the organisation.
_Avoid_: Hosted mode, cloud mode

**Local profile**:
Proposal: the Deployment profile in which one installation serves one user on the user's own machine. The user takes the role of the Operator. A consumer, such as the IntelliJ plugin or an agent host, or the user starts the backend as a process. The IntelliJ plugin starts one backend process per Project. The backend listens only on a loopback address, holds one SQLite store per Project, and shares no data with another installation.
_Avoid_: Embedded mode, desktop mode, standalone mode

**Label**:
A named tag of one ITS Source, such as the GitHub label "bug", that the users of the ITS Source attach to Issues and Change Requests. A Label is identified by its Source and its name; an Issue has a Label through a Link.
_Avoid_: Tag, category

**Provider event**:
One change that an ITS Source or a CI Source records with its own id, its own time and its author, such as a Jira changelog entry, a GitHub issue event or a GitLab resource event. Each Reported fact from the change carries the id of the Provider event, and the Provider event has the Link "authored by" to the Account of the author.
_Avoid_: Activity

**Issue**:
A tracked item of work or reported problem in an ITS Source.
_Avoid_: Ticket

**Status category**:
Where the work of an Issue stands, as one value of a flat set per Project. Binocular ships the values to do, in progress and done, and the Operator adds further values, such as "in review" or "released". A GitHub or GitLab Issue that is open is to do, and one that is closed is done, unless an Attribute mapping says otherwise; a Jira Issue takes the status category of its Jira status.
_Avoid_: State, status (the per-workflow status of Jira), resolution

**Change Request**:
A proposal to merge changes into a Ref, tracked in an ITS Source.
_Avoid_: Pull Request, Merge Request (provider terms)

**Note**:
A piece of discussion text attached to an Issue or a Change Request.
_Avoid_: Comment

**System Note**:
A Note that the Provider writes for a change on an Issue or a Change Request, such as the GitLab Note "added ~bug label", instead of a person writing the Note. A System Note is a Note; its text states no Fact about the Issue or the Change Request.
_Avoid_: System comment, activity note

**Milestone**:
A named target of an ITS Source with a due date, such as a GitHub milestone or a GitLab milestone, that Issues target.
_Avoid_: Version

**Sprint**:
One fixed period of a cadence in which a team works on the Issues planned in the period, such as a Jira sprint or a GitLab iteration.
_Avoid_: Iteration (the GitLab name), timebox

**Quality analysis**:
One run of a code-quality tool of a QA Source on one Commit, such as one Sonar analysis, with its quality gate status and its measures. Proposal: the Source kind QA, goal G16 of `docs/project/vision.md`.
_Avoid_: Sonar analysis, scan, report

**Pipeline Run**:
One execution of a CI Source's automation for a Commit, identified by the Provider's id of the pipeline or workflow run. A retry stays the same Pipeline Run; the retried work is new Pipeline Jobs of the Pipeline Run.
_Avoid_: Build, workflow run

**Test case**:
One automated test that the test reports of a CI Source name, identified by its suite name, its class name and its test name, such as `LoginTest.rejectsBadPassword` in the suite `unit`.
_Avoid_: Test (alone), spec

**Test result**:
The outcome of one Test case in one Pipeline Run, such as passed, failed or skipped, with the duration and the failure message.
_Avoid_: Test run, test execution

**Pipeline Job**:
One unit of work of a Pipeline Run, such as a GitLab job or a GitHub workflow job, identified by the Provider's id of the job. A retry of a Pipeline Job is a new Pipeline Job.
_Avoid_: Job (an Indexing Run avoids "job"), build step

### Pseudonymization

**Identifying attribute**:
An attribute of an entity that the domain model marks because the attribute points at a person. The domain model (G1 in `docs/project/kickoff.md`, drawn in `docs/architecture/domain-model.md`) marks the identifying attributes of each entity. Examples are the name, the email, the login, the provider user id and the avatar of an Account. Every Provider attribute that no Attribute mapping maps to a Canonical attribute counts as an Identifying attribute.
_Avoid_: Personal field, PII field

**Pseudonymization**:
The replacement of every identifying attribute in Binocular's output with the Pseudonym of its Account. Pseudonymized output stays personal data, and Pseudonymization does not stop deliberate re-identification (ADR 0006).
_Avoid_: Anonymization, masking

**Pseudonymization layer**:
The component that performs Pseudonymization for every mount and every export. Proposal (ADR 0006): the Pseudonymization layer is one read-side decorator in `core`, and the Indexing Run never passes through the Pseudonymization layer.

**Pseudonymization switch**:
The setting of one mount (`mcp`, `web`) or of the export that turns the Pseudonymization layer on or off. Proposal (ADR 0006): every Pseudonymization switch is on by default.

**Pseudonym**:
A readable stand-in for one Account, such as `Author 3f9c`. Proposal (ADR 0006): `core` derives the Pseudonym from the Account and the Pseudonymization key, and every mount and every export of one installation shows the same Pseudonym for the same Account.
_Avoid_: Alias, handle, anonymous id

**Pseudonymization key**:
The secret of one installation from which `core` derives every Pseudonym. The operator sets the Pseudonymization key in Binocular's configuration. Proposal (ADR 0006): a one-shot CLI command generates a new Pseudonymization key, and the operator puts the new Pseudonymization key into Binocular's configuration.
_Avoid_: Salt, pepper

### Compatibility

**Legacy mount**:
The mount that serves the frozen GraphQL schema of the old backend at `/graphQl`, read-only, so that `binocular-frontend-new` runs on the new backend without a change to the production code of `binocular-frontend-new`. Proposal (`docs/project/vision.md`, goal G3 and constraints C5 and C11): the Legacy mount reads through the read ports of `core`, serves without authentication, listens on the bind address that the Operator configures (`127.0.0.1` by default), serves each Project `P` at `/p/P/graphQl` and the default Project also at `/graphQl`, and from v1.1 serves the Legacy export at `GET /api/db-export` on port 48763.
_Avoid_: Compatibility layer, old API, Foxx (for the new backend)

**Legacy export**:
The export of one Project's data in the layout that the old backend writes with `--export`: one JSON file per ArangoDB collection of the old backend, with the ArangoDB fields `_key`, `_from` and `_to`. The offline mode of `binocular-frontend-new` loads a Legacy export into PouchDB in the browser, and the demo page of the `INSO-World/Binocular` repository is built from a Legacy export. Proposal (`docs/project/vision.md`, goal G9): from v1.1 the CLI writes the Legacy export to a file, and the Legacy mount serves the same Legacy export at `GET /api/db-export`.
_Avoid_: PouchDB export, PouchDB format, portable database (a deferred, different format; `docs/project/roadmap.md`)

**Parity test**:
A test that sends one of the 23 GraphQL queries of `binocular-frontend-new` to the old backend and to the new backend over the same indexed data, and compares the two answers after sorting every list in both answers by the same key. A difference fails the parity test unless the difference is recorded as an accepted difference: the query, both answers, and the reason, with the Source deciding which answer is correct (`docs/project/vision.md`, constraint C4). The Legacy mount reproduces every output quirk that a 23-query reads, bug for bug. The accepted differences are exactly the rows of the section "Deviations from the Legacy backend" of each domain-area doc, which the parity harness reads from a file in `driving/legacy/src/test/resources`. A difference in the Ownership fields that comes from the diff algorithm or from the handling of renames and merges is an accepted difference by rule, recorded with its cause.
_Avoid_: Golden master (as a domain term)

**GitLab archive**:
The export file of one GitLab project, which holds the repository as a git bundle and the Issues, Merge Requests, Notes and pipelines of the GitLab project as JSON objects. Proposal (`docs/project/vision.md`, goal G15): from v1.2 a Project declares a GitLab archive as one Source per Source kind VCS, ITS and CI of the Provider GitLab; the git indexer reads the git bundle, an archive adapter inside `indexer/gitlab` maps the JSON objects to the data model, and the Operator names the original GitLab host as the Provider instance.
_Avoid_: Dump, backup
