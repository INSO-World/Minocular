---
status: "deprecated"
deprecated-on: "2026-12-02"
superseded-by: "the owning docs of each decision (root AGENTS.md, table 'Where things are owned')"
citations: "the numbers of the decisions, such as 'decision 6b', stay valid as citations"
---

# Concept review — 2026-11-23

**Deprecated on 2026-12-02.** This review is a dated record of 2026-11-23. The owning docs hold each decision of the section "Decisions taken in the review walk-through (2026-11-23)", and each question that a decision leaves open. Read the owning doc, not this review. Other docs cite a decision of this review by its number, for example "decision 6b"; each number stays valid as a citation.

A second critical review of the Binocular backend concept, as of commit `b7e6fac` (docs
only, plus the ArchUnit tests in `app/src/test`). It covers the glossary, ADRs 0001–0007,
`docs/architecture/` (domain model, the twelve domain-area docs, ports, indexing run,
modules, use cases), `docs/project/` (vision, roadmap, kickoff, engineering practices) and
the module `AGENTS.md`/`CONTEXT.md` files. Line numbers drift; sections are named.

Severity:

- **[B] Blocker:** the model gives a wrong result or contradicts itself, and code written
  against it would be wrong. Settle this before step R1/R2 code.
- **[M] Major:** a gap or a contradiction that will cause rework or a drift report.
- **[m] Minor:** stale text, wording, process.

Section 0 re-checks the review of 2026-11-11. Sections 1–7 are new findings.

---

## 0. Status of the 2026-11-11 findings

| Finding | Status now | Note |
|---|---|---|
| 1.1 Fact not specified | **Resolved** | ADR 0002 amendments "shape of a Fact", "Fact identity", "absence"; `recording.md`. Bitemporality is still missing, see 1.4 below. |
| 1.2 No time-aware read model | **Open** | Read ports still batch by id only, see 3.1. |
| 1.4 Pipeline Run contradicts itself | **Resolved** | `ci.md`, glossary Pipeline Job. |
| 1.6 Account scope | **Resolved, but stale text left** | Now per Project. ADR 0002 "Account identity" and `indexing-run.md` row 11 still say otherwise, see 6.1. |
| 1.7 One Source per Project | **Resolved by decision** | Non-goal N7: index twice. |
| 1.8 Stable key of a Source | **Open** | Still undefined in `CONTEXT.md` Source. |
| 1.9 Mention resolution | **Partly** | G18 proposal; two GitHub/GitLab ITS Sources still undecided, see 2.6. |
| 1.10 Personal data | Resolved (ADR 0006) | B14 erasure still undecided. |
| 2.1 Global run lock | **Marked resolved, but it is not** | The checkbox cites "the ADR 0002 run-lock amendment". ADR 0002 has no such amendment. The glossary, ADR 0002, `indexing.md` invariant 4, `domain-model.md` and `use-cases.md` all still say "at most one run against a store". See 1.3. |
| 2.2 Cancellation can take hours | **Open** | Invariant 6 makes it a rule. |
| 2.3 Rewritten history | Partly | Ref positions are Observed facts now. The glossary still says incremental "cannot reliably see … rewrites", which is false for VCS. |
| 2.4 Incremental runs lossy | Moot for v1.0 | v1.0 does full runs only, see 4.1. |
| 2.5 State read for Observed facts | **Open** | Invariant 9 needs the read; `FactLog` still lacks it. See 3.2. |
| 2.6 Linking on every append | **Open, and worse** | Mentions are now found on rebuild. See 3.3. |
| 3.1 gix | Deferred | Still a pom module that `app` depends on. |
| 3.2 ArangoDB parity | Deferred | Parity dropped, but it is still a pom module and is drawn as implementing every store port. |
| 3.3 Static demo | Resolved by the Legacy export | `sql/CONTEXT.md` and ADR 0002 still call the portable DB a public contract, see 6.1. |
| 3.4 Frontend compatibility last | Resolved | Legacy mount first (R1). |
| 3.5 MCP arbitrary GraphQL | **Open** | No depth or cost limit appears anywhere. |
| 3.6 OAuth heavy | **Open** | ADR 0004 is still `accepted` before the M1b probe. |
| 4.1 No CI | Partly | CI exists. The doc checks (Mermaid, module-in-diagram, symlinks) are still claimed by `engineering-practices.md` and do not exist. |
| 4.2 No ArchUnit | Resolved | `app/.../ArchitectureTest.kt`. |
| 4.3 No CODEOWNERS | **Open** | Still claimed by `engineering-practices.md`. |
| 4.4 Deny-list layer rules | Not re-checked | |
| 4.5 Broken `CLAUDE.md` symlinks | **Open** | `CLAUDE.md` is still 9 bytes and `core.symlinks=false`. |
| 4.7 Smaller contradictions | **Open** | `core/AGENTS.md` still says the contract suites "live here". ADR 0004 pins Boot 4.1.2, but the parent is now 4.2.0. |
| 5 Process items | **Open** | The pre-commit hook re-stages whole files; this is now documented as a "shortcut" instead of fixed. |

---

## 1. Correctness of the model (blockers)

### 1.1 [B] The Baseline fact gives a wrong Current state
- **Problem:** ADR 0005 says "the projection applies the Baseline fact first and the
  reported Facts after it". A Baseline fact holds the value seen at run time. Reported
  facts inside the window are older than that.
  - **Counter-example:** the window is 2024 (closed), and Issue #12 dates from 2023. It was
    reopened on 2024-06-01 and closed again on 2025-02-01, outside the window. The run of
    2026 records Baseline `state = closed` and the in-window Fact `reopened 2024-06-01`.
    Applying the Baseline first gives the Current state **open**. Wrong.
  - **Contradiction with `recording.md`:** "the next Fact about the same attribute … ends
    the value". By time, the Baseline (2026) is the *latest* Fact, so it ends every
    in-window value. The two ordering rules give different projections, so invariant 13
    (rebuild = batches) cannot be specified.
  - **"As of T" breaks:** for any T inside the window the title is unknown, or the 2026
    title, depending on which rule wins.
- **Fix idea:** decide one rule. Either a Baseline is valid *from the window start* with an
  explicit "value as seen at T_obs" (needs a second time, see 1.4), or a Baseline only fills
  attributes for which no in-window Fact exists.
- **Where:** ADR 0005 "What is in the window"; `indexing.md` rule 18; `recording.md`
  "The fields of a Fact" (the "until" row).

### 1.2 [B] The Index window cuts the parent chain, so Reachable Commit breaks
- **Problem:** the walk stores only Commits whose author date is in the window (ADR 0005,
  invariant 17). Reachability is computed "from the latest Ref Facts and the parent
  Commits" (`vcs.md`). Author dates are not monotonic, so an in-window Commit C1 can have an
  out-of-window parent P whose own parent C0 is in the window again.
  - The projection walks parents over *stored* Facts, so it stops at P.
  - C0 becomes "not reachable", and the Legacy mount (C17) hides it.
- **Fix idea:** store the parent edges (or a minimal Commit stub) of every walked Commit,
  even outside the window. Or compute reachability during the walk and record it as an
  Observed fact.
- **Where:** ADR 0005 "What is in the window"; `vcs.md` "Ref and Reachable Commit".

### 1.3 [B] The run lock plus "mark any active run Interrupted" kills live runs
- **Problem:** "A starting process marks any run it finds still active as Interrupted"
  (glossary, ADR 0002, `use-cases.md`). Since B20, runs are also started through a command
  endpoint inside the long-running `serve` process. Two things then break:
  - A cron `index` (the documented scheduled sweep) that starts while `serve` is indexing
    marks the live run Interrupted.
  - A `serve` restart does the same to a CLI run.
  - There is no lease or heartbeat, so "still active" cannot tell a dead run from a live
    one. The 2026-11-11 checkbox claims a lease amendment that was never written (see
    section 0).
- **Also:** one lock per *store* still means a multi-hour GitHub full run blocks every
  other Project. That matters more now, because v1.0 does only full runs (4.1).
- **Fix:** write the amendment for real: a lock per Project (or per Source), with a renewed
  lease, where only an expired lease is marked Interrupted. Update the glossary Indexing
  Run, ADR 0002 (2026-11-08), invariant 4, `domain-model.md` "Consistency boundaries",
  `use-cases.md` and the `RunRegistry` suite.

### 1.4 [M] One time per Fact is not enough
- **Problem:** a Fact has one "from" time and no record time. The record time is only
  reachable through lineage (field 8 → run start/end). Three places need it as a
  first-class value:
  - **Baselines (1.1):** a value "seen at T_obs" that is meant to stand for the window
    start.
  - **Observed facts:** "changed somewhere between run R7 and R8" (`recording.md`
    Reported/Observed row 2). This is an interval, but it is stored as a point at R8.
  - **Out-of-order arrival:** this is the stated blocker of "Backfill" in the roadmap.
- **Fix idea:** add an explicit observed/recorded time (or "valid-from lower bound") to the
  Fact before the format freezes. C13 says the format freezes at v1.0.

### 1.5 [M] The Fact identity contains the whole value
- **Problem:** the value is part of the 7-field identity. Values include whole Blob
  contents (`vcs.md` point 4), Issue bodies and commit messages. A unique index over
  arbitrary-length text is impractical in SQLite/PostgreSQL. A store will quietly hash it,
  and then the stores' identities differ unless `core` defines the hash.
- **Fix:** define the identity as fields 1–3, 5–7 plus a `core`-computed value digest.
  Store Blob content outside the Fact log, keyed by Blob hash (it already is an entity).

### 1.6 [M] The Checkpoint in the consistency scenario contradicts invariant 6
- **Problem:** `domain-model.md` "Consistency boundaries" row 1: "appends batch 1 with …
  the Checkpoint of batch 1 … the next run continues from the Checkpoint of batch 1".
  Invariant 6 and `indexing-run.md` say a Ref's Checkpoint advances only after the whole
  walk. One of them is wrong.
- **Consequence of invariant 6:** cancelling the first walk of a large repository waits for
  the whole walk, and an Interruption redoes all of it (old 2.2).

### 1.7 [M] ADR 0007: "nobody catches" vs "the run ends as Failed"
- **Problem:** row 3 says no code in `core` catches the exception, and "the run ends as
  Failed". Something must catch the exception to write Failed through `RunRegistry`.
  - If the store is the thing that failed (full disk, lost connection), that write also
    fails. The run stays "active" until 1.3's "next process marks it Interrupted", and in a
    long-running `serve` process that never happens.
  - Rule 2 says "a store port returns no failure value", yet `RunRegistry.begin` returns
    `AlreadyActive`/`WindowMismatch`. That is fine as a row 1 outcome, but the rule needs
    to say so.
- **Fix:** name the one place that catches (the use case's outer boundary), what it does
  when recording Failed fails, and how a live process recovers.

---

## 2. Domain-model gaps

### 2.1 [M] No inbound port for a rebuild, yet everything depends on rebuilds
- **Problem:** many things are "rebuilt without an Indexing Run":
  - a change of the diff algorithm, the Author matching strategy or an Attribute mapping;
  - a new ITS Source finding old Mentions;
  - an upgrade (C13).
  But `use-cases.md` has no `RebuildProjections` port. Nobody says who triggers a rebuild,
  whether it holds the run lock, whether it is per Project, or how long it takes. Over all
  Blobs and Ownership, a rebuild is a full re-diff of the history.
- **Also:** projections are persisted "in the same transaction as the append", so a mapping
  change leaves the persisted projections stale until a rebuild runs. Nothing marks them
  stale.

### 2.2 [M] The `core` layer rule 8 contradicts where rebuilds live
- **Problem:** `core/AGENTS.md` rule 8 says `recording` depends only on `project`. But
  `recording` owns "the Current state and the rebuild of a projection" (catalog row 3), and
  the projections need `vcs` (Reachable Commit, diff hunks, Ownership), `links` (Mentions),
  `accounts` (Author matching) and `its` (Status category groupings).
- **Fix:** either the rebuild lives in an orchestrating area (`indexing`?), or rule 8 is
  wrong. Settle it before the packages exist, or the ArchUnit test will fail on the first
  projection.

### 2.3 [M] Ownership for "every file in every Commit" is unbounded
- **Problem:** G13 requires "the Ownership of every file in every Commit" within 33 min (one
  tenth of 5 h 30 min). The glossary defines Ownership per (Commit, file) from stored Blobs.
  For C commits and F files that is O(C×F) blame states. Even incrementally, that means
  storing every Blob of every File change (`vcs.md` point 4) and re-diffing on every
  algorithm switch.
- **Questions:**
  - Is Ownership needed for unchanged files at each Commit, or only at the head and for the
    changed files?
  - Is it persisted (storage) or computed on read (SE1 says "on read")?
- **Parity:** `CONTEXT.md` Parity test makes every Ownership difference that comes from the
  algorithm, renames or merges "an accepted difference by rule". That waives parity for
  exactly the expensive, error-prone part, while C4 makes parity the v1.0 gate.
- **Default:** the default is `histogram`, but `git blame` and the `DiffEngine` suite
  reference `myers`. The default then never matches the reference tool.

### 2.4 [M] Invariant 15 makes "every unmapped attribute is identifying" pointless or wrong
- **Problem:** invariant 15 says "read ports return Canonical attributes only". Then no
  unmapped attribute ever leaves through a mount, and ADR 0006's amendment protects nothing.
  At the same time:
  - RE1 wants "all Facts of the Project";
  - the Legacy mount serves System Note bodies (Provider attributes);
  - ADR 0002 "reading Facts" has the export read Facts through the read ports.
  Either the read ports return Provider attributes (then the amendment matters, and
  invariant 15 is wrong) or they don't (then RE1 and the export can't be served).

### 2.5 [M] Pseudonymization rules contradict each other
- **"Known" Account:** ADR 0006 guarantee 3 says an Account is known when *any* Project in
  the store contains it. The ADR 0005 consequence says it is known *only in the Project
  that holds it*.
- **Filtering:** "the engine accepts Pseudonyms as filter values". A keyed hash cannot be
  inverted, so the layer must hash every Account of the Project to find a match, or store
  the Pseudonyms. B13 leaves that open, so guarantee 2 has no design.
- **"Single place":** the filter rejection lives in the `graphql` engine, so the
  Pseudonymization layer is no longer the single place (ADR 0006 "The layer").
- **Pseudonym inputs:** they use the Account key, and the Author matching strategy can
  change the key (`accounts.md`, Undecided). Pseudonyms would then silently change across
  a rebuild.

### 2.6 [M] Mentions: number spaces and keyword semantics
- **Shared number space:** GitHub Issues and Pull Requests share one number space. `#12`
  can be a Change Request, but `links.md` always resolves `#12` to an Issue (S, `#12`).
- **Keyword semantics:** "fixes #12" yields the Link type "closes". Closing keywords are
  provider-specific and only take effect on a merge into the default branch. Deriving
  "closes" from any message, even an unmerged commit on a fork, overstates the relation.
  "mentions" is the honest type, with "closes" left for the Provider to report.
- **Two GitHub/GitLab ITS Sources:** still undecided (G18).

### 2.7 [m] Smaller model questions
- **Source key:** the Source's "stable key that survives a change of its location" is still
  undefined (old 1.8). This is now worse, because the Fact identity contains the Source.
- **Label:** Label is keyed by name, so a rename yields a new Label plus `present no`, and
  the history of `labelled[Label bug]` points at a "deleted" Label. This is acknowledged,
  but it affects every "Issues per label" count over time, not only "across a rename".
- **Two Observed clocks:** a GitHub Issue's `state` at creation is a Reported fact with the
  "statement id" `#12`, while the body is an Observed fact at run time. One entity thus
  mixes two clocks with no marker in the projection (TL4 "who changed what in the last 3
  days" will miss or misdate body changes).
- **Commit time:** Facts of a Commit hold from the committer date, but the window filters
  by author date. A cherry-pick from 2024 committed in 2026 is *out* of a 2026 window,
  although all its Facts hold from 2026.

---

## 3. Ports and the read side

### 3.1 [B] The read side cannot answer the use cases
- **Problem:** read ports are "batch by id" and "stores contain no logic". Most use cases
  are range or aggregate queries:
  - TL3 (since a time), TL4 (last 3 days), TL5 (run time over time), TU2 (per week), PM1
    (per sprint), TL6 (per week), SE3/SE4/TU1 (shares of owned lines);
  - G10: "every answer names the Facts it rests on".
  With id-only ports, each of these loads whole Projects into the JVM. This was raised on
  2026-11-11 and is still open, while the use-case table grew.
- **Fix:** add range/time-indexed read ports (by entity kind × time range, by Link target)
  and decide whether aggregation is a `core` projection that is persisted (then name it) or
  computed on read (then bound it).

### 3.2 [M] `FactLog` has no "latest value" read
- **Problem:** invariant 9 ("Observed only when the value differs from the latest known
  value") and `present, yes/no` (rule 4) need the latest value per (Source, entity,
  attribute) on the write path. `FactLog` offers append, read Checkpoint and replay. The
  read ports are for the query side. Old 2.5, still open.

### 3.3 [M] Resolving Links needs a reverse index that no port has
- **Problem:** in `links.md` row 2, reading Issue #12 resolves Links from every Commit
  whose message mentions #12. Mentions are not stored (they are found on rebuild), so this
  requires either a full scan of every stored text per batch, or a persisted Mention
  projection with lookup by target key. Neither is in `ports.md`. The same holds for
  External references (lookup by URL).

### 3.4 [M] MCP and GraphQL have no query cost limits
- Old 3.5, still open. Nested Facts × Links queries from an LLM are unbounded. Add depth,
  complexity and page limits to ADR 0003's consequences.

---

## 4. Product, release plan and security

### 4.1 [B] v1.0 is full-run-only, but the concept is built around incremental runs
- **Problem:** the roadmap moves incremental runs, the Index window and Reset to "after
  v1.0", so every v1.0 run re-reads the full history.
  - **Cost:** for GitHub at 5,000 requests/h, a repository with thousands of Issues and PRs
    (plus events, comments, jobs) takes hours per run. With the global lock (1.3) nothing
    else runs meanwhile.
  - **Freshness:** the TL/SE freshness rule ("a consumer starts a run to update") becomes
    "wait hours".
  - **G13:** 33 min for VCS including Ownership, on every run.
- **Also:** ADR 0005 (accepted), invariants 17 and 18 and the ItsSource/CiSource suites are
  specified now for a feature that v1.0 doesn't ship. That is the most complex part of the
  docs, built ahead of need.
- **Fix:** either bring incremental runs (at least VCS by Checkpoint, ITS/CI by
  `updated_since` plus an overlap window) into v1.0, or record the measured run time as a
  v1.0 known limit.

### 4.2 [B] The Legacy mount is unauthenticated and shows real names until v2.2
- **Problem:** this contradicts several accepted or default rules:
  - ADR 0004 (accepted): "nothing is served unauthenticated".
  - ADR 0006 / G11: "every switch on by default", citing GDPR Art. 25(2).
  - C6 says real names are shown on the Legacy mount and export from v1.0 to v2.2.
  - C5: unauthenticated, and the Operator "puts a login in front" if the bind is not
    loopback.
  - G8: compose publishes the reverse proxy on any address the Operator sets.
  The default production setup of v1.0 (the frontend for tutors and students, i.e. third
  parties' data) is therefore a no-auth, real-name endpoint, plus `GET /api/db-export`
  of a whole Project.
- **Fix:** amend ADR 0004 to name the Legacy mount as an explicit, time-boxed exception (or
  require the proxy's basic-auth in the compose file). Move the Legacy Pseudonymization
  switch before v2.2, or state in ADR 0006 that its default-on rule does not hold until
  v2.2.
- **Ports:** G3/G9 serve `/api/db-export` "on port 48763", while G8 serves everything on
  one origin through a proxy. Say which one is right.

### 4.3 [M] Starting runs from a consumer has no workable path
- **The B20 command endpoint is hosted nowhere:** it is not in `modules.md` (`web`? `app`?
  `legacy`?).
- **"Only a Reader whom the Operator allows" needs authorization:** ADR 0004 defers all
  authorization depth, and OAuth itself arrives only in v2.0.
- **The pilot's "the user starts a run from the consumer":** the consumer is
  `binocular-frontend-new`, which may not change its production code (N8) and sends no
  credentials.

### 4.4 [M] Almost everything is still a Proposal, yet accepted ADRs build on it
- **Problem:** vision.md: "every statement … is a proposal". The roadmap: "Proposal". ADR
  0006 is `proposed`. Meanwhile:
  - accepted ADRs (0002, 0005) and invariants (16) depend on ADR 0006;
  - domain docs record "Decision (Product Owner, …)" against goals (G16–G18) that are
    unaccepted Proposals;
  - MB, who has the last word, hasn't seen the vision.
  A change in MB's review would invalidate accepted decisions without an ADR change.
- **Fix:** get the vision and roadmap accepted (or rejected) before more domain decisions
  are layered on top. Mark decisions that depend on an unaccepted goal as conditional.

### 4.5 [m] Scope vs. capacity
- The plan has 18 goals, 17 constraints, 12 domain areas, 11 ports, 5 driving adapters, 2
  stores and 2 git indexers, with roughly 6,400 lines of Markdown and no production code
  after three weeks.
- C10 says BUSY colleagues "working with agents" rebuild it.
- The "drift is a major bug, stop the work" rule, combined with the internal drift listed
  in section 6, means the first coding week will mostly produce drift reports.

---

## 5. Architecture and build

- [M] **`gix` and `arangodb` are pom modules, and `app` depends on them**, although both
  are "after v1.0, release undecided". They cost build time, Renovate PRs, contract-suite
  wiring and `AGENTS.md` upkeep now. Remove them from the reactor until their release.
- [M] **The diff engine lives in `jgit`:** `DiffEngine` is implemented only by `jgit`, but
  `gix` is meant as an interchangeable `VcsSource`. A gix-only installation still needs
  jgit, so "strictly interchangeable" (ADR 0001) holds only for the walk.
- [m] **ArchUnit runs in `app`, so `core`'s own test run does not check `core`'s layer
  rules.** That is acceptable, but `core/AGENTS.md` should say so where it lists the tests.
- [m] **Legacy mount through read ports:** ADR 0001's amendment says "Mounts reach `core`
  only through `graphql`". `legacy` is an exception, recorded only as a *Proposal* in
  `modules.md`. ADR 0001 (accepted) needs the amendment, or `legacy` violates an accepted
  ADR.

---

## 6. Stale or contradictory text (fix in one sweep)

### 6.1 Contradictions between files
| Where | Says | But |
|---|---|---|
| ADR 0002, amendment "Account identity", git bullet | `Alice@…` in P and `alice@…` in Q "are one git Account" | Superseded by "entity identity" (per Project), but not marked as superseded |
| `indexing-run.md`, scenario row 11 | "P and Q both contain Account X … Account X stays" | Accounts belong to one Project; a Reset deletes them |
| ADR 0005, "Several date ranges" option | "Undecided: whether two Sources may point at the same remote location" | Roadmap "Settled": two Projects may each declare a Source at one location |
| ADR 0002, Consequences; `infrastructure/sql/CONTEXT.md` | The portable database is a public, versioned contract | Roadmap: portable DB is deferred; the Legacy export feeds the demo |
| ADR 0002, Decision "Projections live in `core`" | "Query ports read the projections" | Replaced by the 2026-11-12 amendment, but the Decision text still stands unmarked |
| Glossary Run mode | Incremental "cannot reliably see … rewrites" | Ref positions are Observed facts each run; force-pushes are seen |
| ADR 0005 consequence (last) vs ADR 0006 guarantee 3 | Account "known only in the Project that holds it" | "known when any Project in the store contains" |
| `domain-model.md` consistency row 1 vs invariant 6 | Checkpoint per batch | Checkpoint only after the whole walk |
| ADR 0004 | Boot 4.1.2, Security 7.1 | Parent is 4.2.0 (Renovate) — prose pins versions again |
| `core/AGENTS.md` "Test" | Contract suites "live here" | They live in `core-testkit` |
| Root `AGENTS.md` | "no source code yet" | `app/src/test/kotlin/.../architecture/*` exists |
| `engineering-practices.md` | CODEOWNERS; CI checks Mermaid, module-in-diagram, symlinks | None of these exist |
| `use-cases.md`, column "Milestone" | M1, M1b, M3, M4 | Milestones were replaced by R1–R4/v1.x; only a mapping table remains |
| ADR 0005 Decision vs `ports.md` row 11 / `ItsSource` | "one Baseline fact" in places | Changed to one per attribute; check all mentions |

### 6.2 Tooling
- `CLAUDE.md` files are still 9-byte "AGENTS.md" text files on Windows (`core.symlinks=false`).
  The project instructions therefore load only by accident. Replace them with `@AGENTS.md`
  include files, or set and document `core.symlinks=true` plus Developer Mode.
- The pre-commit hook still re-stages whole files. This is now documented as a "shortcut"
  in the hook itself instead of being fixed.

---

## 7. What is good (keep it)

- The Fact model is now concrete: 8 fields, worked examples, and rejected options with
  reasons. The "absence is a value" rule and "open capture, closed interpretation" are
  sound choices.
- The worked example (three scenes) and the scenario tables can become tests directly.
- The error model (ADR 0007) is clear and compiler-enforced.
- Freezing the old schema behind a Legacy mount, with parity tests first (R1), is the right
  order.
- The honest non-goals (N1 not anonymization, N9 no live sync) and the evidence markers in
  the research.

---

## Decisions taken in the review walk-through (2026-11-23)

Not yet applied to the owning docs.

| # | Finding | Decision |
|---|---|---|
| 1a | 1.3 | The run lock is **per Project**: at most one active Indexing Run per Project; runs of different Projects may run in parallel. |
| 1b | 1.3 | Liveness is a **renewed lease**: an active run renews its lease (about every 30 s, expiring after about 2 min), and only a run whose lease has expired is marked Interrupted. |
| 2a | 1.1 (gap in `recording.md`) | `recording.md` states the Current state rule: the value of an attribute at T is the latest Fact with "from" ≤ T, per Source, entity and attribute, ordered **by the "from" time**, never by append order. Ties need a tiebreak (open: e.g. the Provider's own id). |
| 2b | 1.1 | ADR 0005's rule "the projection applies the Baseline fact first and the reported Facts after it" is **removed**. A Baseline fact is ordered by its own time like every other Fact; early-window "as of" answers for a Truncated attribute are "unknown". |
| 3a | 1.4 | **No record-time field.** The eight fields stay; "what was known at T" is answered through the lineage (field 8 → start time of the Indexing Run). |
| 3b | 1.5 | **`core` computes a value digest.** The Fact identity is fields 1–3, 5–7 plus a SHA-256 of the canonically encoded value, computed in `core` so every store derives the same identity; the value itself is stored as-is next to the digest. Open: the canonical encoding of each of the six value types. |
| 4a | 3.1 | **Range read ports are added.** Batch-by-id stays for the resolvers; new paged list ports per kind of entity filter by a time range and by a Link (e.g. Commits of P with "from" in [T1, T2); Issues linked to Sprint S). Aggregation (per week, shares) stays in `core`; stores only filter and sort. |
| 4b | 3.2 | **`FactLog` gains a latest-value read**: the latest Facts for a batch of (Source, entity, attribute) keys, on the write side, outside the Pseudonymization layer, covered by the `FactLog` contract suite. |
| 4c | 3.3 | **Unresolved Link targets are persisted.** The Link projection keeps each unresolved Link with its target key (an entity key such as (S, `#12`), or a URL); a read "unresolved Links by target key" lets a batch resolve exactly those. Mentions stay non-Facts; the index is a projection and is rebuilt on rebuild. |
| 5a | 4.1 | **Incremental runs ship in v1.0**: VCS from the Ref Checkpoint; ITS and CI from a time Checkpoint with the Provider's `updated_since` filter and an overlap window. Full runs stay, for deletions (`present, no`). The Index window and the Reset stay after v1.0. |
| 5b | 4.2 | **v1.0 is not online**, so ADR 0004's "first day online" is not v1.0, and Pseudonymization is not needed at the start; C5 and C6 stand. Follow-up: G8 lets the Operator publish the proxy on any address, including `0.0.0.0`; the docs must state that v1.0 is a local installation and that publishing beyond loopback is outside v1.0, and ADR 0004 must name the release in which the query surface first goes online. |
| 6a | 2.1 | **New inbound port `RebuildProjections(projectId)`**, which takes the Project's run lock like an Indexing Run. `app` stores a fingerprint of the configuration that projections depend on (Attribute mappings, diff algorithm, Author matching strategy, ITS Sources of the Project); on start, `app` rebuilds every Project whose fingerprint changed, and the CLI can call the port explicitly. |
| 6b | 2.2 | **The rebuild is orchestrated in the domain area `indexing`.** `recording` keeps the Facts, the Fact identity and the generic Current state rule (2a); each domain area owns its own projection; the rebuild use case lives in `indexing`, which may depend on every domain area. Rule 8 of `core/AGENTS.md` stays. |
| 7a | 1.6 | **The Checkpoint of a Ref advances only after the whole walk** (invariant 6 stays). The scenario row 1 of `domain-model.md`, "Consistency boundaries", is wrong and is fixed. `CONTEXT.md` gains the term **Walk**: the traversal of a VCS Ref from the Commit it points at, back through the parent Commits, to the Ref's Checkpoint or the root, in batches. |
| 8a | 2.3 | **The Ownership is persisted per File change only** (the files a Commit touched). The Ownership of an untouched file at Commit C is the Ownership of its latest File change at or before C, found on read. G13's "every file in every Commit" and the glossary Ownership change accordingly. |
| 8b | 2.3 | **TODO, not decided:** which diff algorithm is the default and how strict the Ownership parity is. Steps: (1) find the diff algorithm the old backend uses; (2) decide the default (`histogram`, `myers`, or the old backend's); (3) replace "accepted difference by rule" for Ownership in `CONTEXT.md` (Parity test) with a list of reviewed cases, or keep it and state that Ownership parity is not checked in v1.0. Must be settled before step R2 is done (C4, G13). |
| 9 | 2.4 | **TODO, not decided:** whether "Canonical only" (invariant 15) governs interpretation only, or the output of the read ports too. Conflicts to resolve: RE1 "all Facts", the export reading Facts through the read ports (ADR 0002, "reading Facts"), System Note bodies on the Legacy mount (`its.md`), and ADR 0006's amendment "unmapped Provider attributes". Settle with the design of the Legacy export (v1.1), and before the read port stubs encode invariant 15 as a type. |
| 10a | §5 | **`gix` and `arangodb` stay** as pom modules and as dependencies of `app`. |
| 10b | 1.2 | **Every walked Commit stores its parent links**, also outside the Index window: a Commit stub with only the hash and the parent Commits. Reachability stays a projection over the stored parents (invariant 12 unchanged). Recorded in ADR 0005, "What is in the window". |
| 11a | 2.6 | **`#n` resolves to an Issue or a Change Request.** The GitHub `MentionFinder` yields "number n of Source S", and `core` resolves it to whichever of Issue (S, `#n`) or Change Request (S, `#n`) the store holds; the GitLab `MentionFinder` finds `#n` (Issue) and `!n` (Change Request). |
| 11b | 2.6 | **A Mention always yields the Link type `mentions`**, with the keyword (such as `fixes`) kept on the Link. `closes` comes only from the Provider (a GitHub `closed` event with `commit_id`, the GitLab "closed by" relation). The examples in `links.md` and `domain-model.md` Scene 2 change from "closes" to "mentions". |
| 11c | 2.6 | **Kept undecided:** how `#n` resolves in a Project with two GitHub or GitLab ITS Sources (glossary Mention, G18). Smaller gaps for the section 6 cleanup: Mentions in Issue and Note bodies have no example; "Mentions" on the read ports of `ports.md`; the `@mention` of ADR 0006 is a different thing from a glossary Mention. |
| 12a | 1.8 | **The key of a Source is an id that the Operator chooses** in the Project configuration, such as `backend-git`. A change of the URL keeps the id, so no Fact is orphaned. Binocular warns when a configured id disappears or a known URL appears under a new id. The Provider's repository id is stored as an attribute of the Source. |
| 12b | 4.3 | **In v1.0 only the CLI starts runs** (and cron calling the CLI). The command endpoint of B20 moves to the release that brings Readers and OAuth (v2.0 or later); its module and the "may start runs" authorization are decided then. |
| 13a | 2.5, 3.4, 3.6 | **TODO for v2.0:** the contradictions of the Pseudonymization rules (2.5), the query depth and cost limits of GraphQL and MCP (3.4), and the probe of static MCP client registration (3.6) are settled before v2.0 starts. Until then ADR 0004 and ADR 0006 have the status `proposed`. |
| 13b | 6.2 | **Every `CLAUDE.md` becomes a regular file containing `@AGENTS.md`**, which Claude Code resolves as an import on every OS. The `CLAUDE.md` bullet of `AGENTS.md` and the symlink claim of `engineering-practices.md` change accordingly. |
| 7b | 1.7 | **`StartIndexingRunUseCase` records Failed at its outermost boundary**: it catches there only, tries `RunRegistry` finish with Failed and the reason, and rethrows. If that write fails as well, the lease (1b) expires and the next start marks the run Interrupted. No other code in `core` catches. ADR 0007 row 3 changes accordingly. |

---

## Suggested order

1. **1.3** (run lock and lease) and **1.1** (Baseline ordering). Both change invariants
   that the R2 contract suites encode.
2. **1.4 / 1.5** (Fact times and value digest). The Fact format freezes at v1.0 (C13).
3. **3.1 / 3.2 / 3.3** (read and write ports): write them before the M1 port stubs.
4. **4.1 / 4.2** (full-run-only v1.0 and unauthenticated real names): product decisions for
   the Product Owner and MB.
5. **2.1 / 2.2** (rebuild port and the layer rule): before the `core` packages exist.
6. **Section 6** in one docs-only PR.
