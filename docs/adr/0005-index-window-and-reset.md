---
status: accepted
---

# Index window per Project, changed only by an explicit, twice-confirmed Reset

A Project can be indexed for a date range instead of its whole history, so that a first index is faster and the store smaller — for demos, pipelines, tests and analyses of one period or version. The window is requested by a run but belongs to the Project: a Project's data covers exactly one Index window, or all history. Changing it deletes the Project's data and re-indexes, and that deletion only happens after the user has confirmed it in two separate steps.

## Decision

### The window

- **The Index window is a date range with an optional end, or all history.** Dates are UTC calendar dates, inclusive at both ends, and are normalised to a half-open range of instants `[start, end)`: `--until 2024-12-31` becomes the end `2025-01-01T00:00Z`. A full ISO instant is taken as given. Two windows are equal when their normalised ranges are equal, so `2024-01-01` equals `2024-01-01T00:00:00Z`. All history is a value of its own and never equals a dated window. An open end means later incremental runs keep moving forward.
- **One window per Project, stored with the Project.** All Source kinds of a Project share it, so Links across kinds are never cut at different dates. A run on an empty Project sets it. A Project is empty while none of its Sources holds a Fact or a Checkpoint, so a run that was interrupted before it stored anything does not bind the Project. Once any Source holds data, the stored window binds.
- **No window flag means the stored window.** `--since` and `--until` request a window, `--all-history` requests all history, and a run with none of them uses what the Project has (all history for an empty Project). Scheduled sweeps therefore never change a window. The flag names are provisional; the CLI spelling is owned by `driving/cli/README.md`.

### Changing the window: Reset

- **A mismatch is rejected by `core`, never resolved silently.** A run whose requested window differs from the stored one returns `WindowMismatch` and changes nothing. The rejection does not depend on whether the earlier runs completed.
- **A Reset takes two steps, so that one flag cannot cause it.**
  1. The rejected run returns, with `WindowMismatch`: the stored and the requested window; for every Source its kind, its Source state and how many Facts, Checkpoints and run records a Reset would delete; which Source kinds the run would re-index; and a **Reset code**.
  2. A second run presents that code, and only then does the Reset happen. `core` derives the code from the Project, the stored window, the requested window and the id of the Project's latest run, and re-derives it inside the atomic call that claims the run (decision of 2026-11-30: the store calls the function `ResetCode.of` of `core` in the transaction of that call and compares). A Reset code issued before the Project's latest run id changed (because a run started after the rejection) does not match; the run that presents it is rejected with a new `WindowMismatch` that carries a new Reset code.
  3. The CLI takes the code as `--reset <code>`. On a terminal it can instead ask the user to type the Project id after showing the rejection and pass the code itself. Without a terminal the user runs the second command explicitly. There is no flag that skips the second step.
- **A Reset deletes all of the Project's data and starts over.** It deletes all Facts, projections, Checkpoints and run records of the Project, in every Source kind, in one atomic operation, sets the new window, and the run continues. This includes Source kinds the run does not re-read: they return to *Not indexed* and the status says so. Every change of the window is a Reset — narrowing, widening, shifting, overlapping, a disjoint range, window to all history and back. Sources belong to exactly one Project, so a Reset never touches another Project's data.
- **A Reset deletes the Accounts of the Project.** Changed on 2026-11-20 by [ADR 0002](./0002-append-only-facts-with-core-projections.md), amendment "entity identity": an Account belongs to exactly one Project, so a Reset of Project P deletes the Accounts of P together with the rest of the data of P, and changes no Account of another Project. The earlier text, under which several Projects contained one Account and a Reset deleted only the references of P to the Account, no longer holds.
- **If the run after a Reset does not complete, no data deleted by the Reset comes back.** The Sources the run had started stay *Incomplete* and are shown as such. The next run continues from their Checkpoints, provided it has no window flag or requests the window that the Reset stored; any other window is rejected as `WindowMismatch`.

### Source state

- **Every Source is *Not indexed*, *Incomplete* or *Indexed* for the Project's current window.**
  - *Not indexed*: no Fact and no Checkpoint is stored for it.
  - *Incomplete*: data is stored, but no run has completed the Source yet. This is the state after an interrupted, cancelled or failed first run, and after a Reset whose run did not finish.
  - *Indexed*: a run read the Source completely up to the window end or, for an open end, up to the time the run started. The **as-of time** of a Source is the start of the latest run that did so.
- **Until a Source is Indexed, every run reads it from its Checkpoints, or from the window start where it has none, whatever mode was requested.** A full run exists to find what disappeared, and a Source that was never read completely has nothing yet that could have disappeared. Reading data a second time is safe because appending a Fact is idempotent (ADR 0002).
- **The diagrams in [`indexing-run.md`](../architecture/indexing-run.md) are the specification** of the window check, of the Source states and of the scenarios below; they become the contract tests of `RunRegistry`.

#### Scenario: an interrupted all-history run, then a windowed run

1. The Project is empty. `index` runs with no window flag: the stored window becomes all history, and the first run starts.
2. The first run stores Facts and the Checkpoint of Ref A, then the process dies during Ref B. The VCS Source is *Incomplete*. The next process to start marks the first run *Interrupted*.
3. `index --since 2024-01-01` is rejected with `WindowMismatch`: a Source holds data, so the stored window (all history) binds, although the index never completed. The rejection lists the VCS Source as Incomplete with its counts, and the Reset code. Nothing was changed and no run record is written.
4. The user either runs `index` without window flags, which continues the work of the first run under all history (Ref A from its Checkpoint, Ref B from the start) until the Source is Indexed, or runs `index --since 2024-01-01 --reset <code>`, which deletes the data of the first run and starts a full run for 2024.

### What is in the window

- **Each Fact is in or out by its own provider time.** A Commit is in when its **author date** is in the window. The author date is when the work was written and survives rebase and cherry-pick, while the committer date changes with them. So a Commit written before the window and merged inside it is out, and the author date can be wrong or forged: the window is a filter for convenience, not a guarantee of content. The walk traverses the whole commit graph and filters each Commit, because dates are not monotonic along history, and the expensive per-commit work only runs for Commits that pass. Changed on 2026-11-23 ([`2026-11-23-concept-review.md`](../review/2026-11-23-concept-review.md), decision 10b): for every Commit that the walk visits outside the window, the store keeps a Commit stub with only the hash and the parent Commits, so that `core` computes the Reachable Commits over an unbroken chain of parents ([`vcs.md`](../architecture/domains/vcs.md), section "Ref and Reachable Commit"). Issues, Change Requests, Notes and Pipeline Runs are fetched with the provider's `since` or `updated_after` filter where one exists (GitHub pull requests have none, so they are listed by `updated` descending and the listing stops at the window start), and only events whose own time is in the window become Facts.
- **An Observed fact carries the time it was observed, so no "no longer present" Fact is recorded for a closed window.** A full run over a window whose end has passed records no disappearances: its Facts are a record of that period, and a later disappearance is outside it. Takedown of single items stays deferred.
- **Entities that begin before the window have Truncated history and one Baseline fact per attribute.** Changed on 2026-11-22 from "one Baseline fact", because a Fact states one value of one attribute ([ADR 0002](./0002-append-only-facts-with-core-projections.md), amendment "shape of a Fact"); the Baseline facts of an entity are one Observed fact for each of the attributes number, title, author and state (`CONTEXT.md`, Baseline fact). A time filter selects entities and events; it does not return older values. A provider returns an entity's *current* attributes, and its changes as events: GitHub has a `renamed` event, GitLab records a title change only as a system note whose types its docs do not describe, and neither event list has a `since` parameter (see [`provider-update-detection.md`](../research/provider-update-detection.md)). So the Project cannot rely on knowing what an entity looked like before the window. For each such entity the run appends one Baseline fact: an observed Fact, dated with the time it was observed, carrying the attributes number, title, author and state of the entity as they were then. It claims nothing about earlier times and is the only kind of Fact exempt from the window. Changed on 2026-11-23 ([`2026-11-23-concept-review.md`](../review/2026-11-23-concept-review.md), decision 2b): `core` orders each Baseline fact by its own point in time, as every Fact ([`recording.md`](../architecture/domains/recording.md), section "Current state"); the earlier rule "the projection applies the Baseline fact first and the reported Facts after it" no longer holds. Example: Issue #12 was opened in 2023 with the title "Crash on start" and renamed to "Crash on start on Windows" in March 2024. With the Index window 2024 it has four records: a Baseline fact with the title "Crash on start on Windows", dated with the time of the run; a reported Fact "labelled bug" dated 2024-02-01; a reported rename Fact dated 2024-03; and `historyTruncated`. No Fact states the title of Issue #12 in January 2024, unless the rename Fact carries the previous title.
- **A Mention whose target is not in the store stays an unresolved Link.** When the target Source has a window, the query surface says the target may lie outside it, so that "outside the window" is not mistaken for "not indexed yet" or "missing".

### Run modes and runs over a closed window

- **Run modes apply inside the window.** A full run re-reads the whole window of an Indexed Source and records "no longer present" only for stored entities inside it. An incremental run of an Indexed Source starts where the Checkpoint is and stops at the window end. For VCS the Checkpoint is a commit: the walk stops there and each new Commit is filtered by its author date. For ITS and CI the Checkpoint is a time, and the read starts at the later of the Checkpoint and the window start.
- **A run of a closed window that has already been read examines nothing and reports "window closed"**, never "no changes". This is the one exception to the rule that a run which examined zero items is a warning.

### What the user can see

- **The query surface shows the boundary.** Per Source: its Source state, the Index window, the as-of time, and the outcome of its last run, including Interrupted, Cancelled and Failed. Per entity: `historyTruncated`. The Run summary names the Source kinds a run did not read, so a run limited to one kind never looks like a statement about the others.

## Considered options

- **Window as Project configuration.** Rejected: the user decides the period when indexing, typically once for a demo or a study; a run flag with a stored window gives the same consistency without a configuration change.
- **Per-run windows without a stored window.** Rejected: the store becomes a patchwork, and append-only Facts cannot tell missing data from data outside a window.
- **Per-Source windows.** Rejected: mixed windows make cross-kind analysis silently misleading ("this Issue has no Commits" when they fall outside the VCS window).
- **Several date ranges per Project (windows with gaps).** Rejected: a Checkpoint is one position, and every gap would add another edge with Truncated history, another cut through Links and another "no longer present" boundary. Two periods are better analysed as two Projects, each declaring the repository as its own Source. Two Projects may each declare a Source at one remote location ([`roadmap.md`](../project/roadmap.md), section "Settled by the vision round of 2026-11-13 and the review rounds of 2026-11-14"; non-goal N7 of [`vision.md`](../project/vision.md)).
- **The run deletes implicitly on a new window.** Rejected: a mistyped date would destroy days of indexing as a side effect.
- **A Reset requested by one flag, such as `--reset` or `--force`.** Rejected: a flag can be added to a command by accident or habit. The two-step Reset code ties the deletion to what the user was shown.
- **Keeping the data of the previous window until the run for the new window completes.** Rejected for now: it doubles the storage for the duration of the run, and the two-step confirmation has already shown the user what is deleted.
- **Entity-level cut (an entity active in the window brings its whole history).** Rejected: larger index, and history outside the requested period leaks in.
- **Backfill instead of a Reset when the window widens or overlaps the stored one.** Deferred: older Facts arriving after newer ones, and Baseline facts next to the real history they stand in for, are not handled yet. A further case is extending only the end of the window forward, which needs no deletion but does need a full re-walk for VCS: Commits skipped as too new lie below the Checkpoint, and an incremental run would not see them. Widening and narrowing are common, but mostly in single runs for demos, pipelines or tests, so the Reset, which re-reads the whole window, is acceptable.
- **A Ref range (`v2.0..v3.0`) as the bound.** Deferred: exact only for VCS. Version bounds may later resolve to the author dates of the tagged Commits.

## Consequences

- ADR 0002's "a run never deletes stored data" gains one exception: a run started with a valid Reset code (see its amendment).
- `StartIndexingRun` takes an optional window and an optional Reset code; `RunRegistry` holds the stored window and performs the Reset in the atomic call that claims the run.
- Projections must handle entities whose history starts mid-way, written once in `core`.
- An entity's number, title, author and state are read at index time, so with a closed window a rename after the window end shows the new name.
- For ITS, a time filter on "updated at or after" removes little for an old window: an Issue from 2015 that was commented on last month is returned by a 2015 window and then filtered out Fact by Fact. The filter removes most Issues only for a window whose start is close to the present.
- Run history does not survive a Reset.
- Proposal (ADR 0006): after a Reset of Project P, P holds no Account until the run after the Reset indexes the Accounts again. The Pseudonymization layer of ADR 0006 counts an Account as known only in the Project that holds the Account, so a Reset of P changes nothing that Project Q shows.
