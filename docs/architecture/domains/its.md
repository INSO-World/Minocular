# ITS

> Domain area `its` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), Issue, Status category, Change Request, Note, System Note, Milestone, Sprint, Label, Provider event. Ports ([`ports.md`](../ports.md)): none of its own; the Source port `ItsSource` lives in the domain area `indexing`. The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `its` holds the tracked work of a Project: the Issues, Change Requests, Notes, Milestones, Sprints and Labels that an ITS Source states.

## Issue and Status category

Decision (Product Owner, 2026-11-20): an Issue has one Canonical attribute for where its work stands, the Status category, with the values to do, in progress and done. The set of values must stay open to extension.

| Provider | What the Provider states | Attribute mapping that Binocular ships | Example |
|---|---|---|---|
| GitLab | `opened` or `closed` | `opened` yields to do, `closed` yields done. The Operator may add an Attribute mapping from a scoped label, such as `workflow::in progress`, to in progress. | `#12` closed on 2026-11-10 has the Status category done from 2026-11-10; reopened on 2026-11-12, `#12` has to do from 2026-11-12. |
| GitHub | `open` or `closed` | `open` yields to do, `closed` yields done. | `#7` closed has done. |
| Jira | a status of one workflow, such as "In Review", in one of the status categories To Do, In Progress and Done | The status category of the status yields the Status category. | `SHOP-123` in "In Review" has in progress. |

Until the read view of a Project says otherwise, the read view defines "closed" as done, and "open" as to do and in progress.

No Canonical attribute holds the reason of a closing, such as the GitHub `state_reason` `not_planned` or the Jira resolution "Won't Fix", because reading "not planned" as "not done" is an assumption about the work, not a statement of the Provider. The reason stays a Provider attribute.

Decision (Product Owner, 2026-11-20): the values of the Status category of one Project form a flat set, open to extension, because every Project uses the values differently. Binocular ships the values to do, in progress and done with the Attribute mappings of the table above. The Operator adds a value for one Source by an Attribute mapping, for example the Jira status "Released" of the Jira Source J to the value "released". A read view in `core` defines, for each Project, which values belong together for a derived value. Example: for the Project of the team of JG, the read view defines "closed" as done and "released", and "open" as to do, in progress, "in review" and "blocked"; "closed Issues per week" counts the Issues whose value belongs to "closed".

Rejected (Product Owner, 2026-11-20): a tree of values below three fixed roots, because a new root, such as "cancelled", would be a change of the domain model, while a flat set lets each Project add any value.

Decision (Product Owner, 2026-11-20): `core` checks that every value of the Status category in a Project belongs to each grouping that a derived value of the Project reads. When a value belongs to no such grouping, the answer of the derived value names the value and the grouping, instead of counting or dropping the Issues of the value without a sign. Example: the Operator adds "released" and does not add "released" to "closed"; the answer of "closed Issues per week" names "released" as a value outside "closed".

Decision (Product Owner, 2026-11-20): "blocked" in the pitch for MB ([`pitch.md`](../../project/pitch.md)) is a derived value that reads both: an Issue counts as blocked when the Issue has a Link "is blocked by" to an Issue whose value of the Status category belongs to "open", or when the value of the Status category of the Issue is "blocked". Example: `SHOP-123` has the Link "is blocked by" to `SHOP-99`, which is in progress, so `SHOP-123` counts as blocked; the GitLab Issue `#12` has the value "blocked" from the scoped label `workflow::blocked`, so `#12` counts as blocked.

## Note and System Note

Decision (Product Owner, 2026-11-21): a System Note is a Note and yields no Fact about the Issue or the Change Request that the System Note belongs to. The store holds the body of each System Note as GitLab writes the body, as every Provider attribute is stored ([`recording.md`](recording.md), section "Attributes: open capture, closed interpretation"), and the Legacy mount serves each System Note unchanged (decision of 2026-11-19 in [`data-needs.md`](../data-needs.md), row "Time log"). A Fact about an Issue that GitLab states comes from a Provider event, such as a GitLab resource event, or from the Issue itself.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds GitLab Issue `#12` of ITS Source S with the title "Login fails". | Indexing Run R8 reads on 2026-11-20T10:00Z the System Note `9102` of `#12`, "changed title from **Login fails** to **Login fails on Safari**", and the Issue `#12` with the title "Login fails on Safari". | The store appends the Note (S, `9102`) with its body and `system: true`, and the Observed fact (S, `#12`, title, "Login fails on Safari", 2026-11-20T10:00Z, Observed) from the Issue. The System Note `9102` yields no Fact about the title. |
| 2 | The store holds no Fact about the label "bug" of GitLab Issue `#12` of ITS Source S. | Indexing Run R8 reads the resource label event `601`, which adds "bug" to `#12` at 2026-11-19T08:00Z, and the System Note `9101`, "added ~bug label". | The store appends the Provider event (S, `601`), the Reported fact (S, `#12`, `labelled[Label bug]`, `yes`, 2026-11-19T08:00Z, Reported, `601`), and the Note (S, `9101`). The label appears once in the labels of `#12`. |

Rejected for v1.0: `core` parses the body of a System Note into Facts, because the wording of a System Note changes between GitLab versions and between the languages of a GitLab instance, and the label of row 2 would come from two statements.

Undecided: whether a later Attribute mapping derives Reported facts from the stored bodies of the System Notes for which GitLab writes no resource event, such as the title change of row 1. The stored bodies make the mapping possible without a new Indexing Run; the trigger is the first use case that needs the exact time of a title change.

## Merge conflict state of a Change Request

Decision (Product Owner, 2026-11-21): the merge conflict state of a Change Request holds only what the Provider states. The Provider returns the merge conflict state and the conflicting files only as current values, so each is an Observed fact ([`recording.md`](recording.md), section "Reported fact or Observed fact"). An Attribute mapping yields the Canonical attribute `has conflicts` with the value `yes` or `no`, and one Fact `conflicting file[path]` per conflicting file ([`recording.md`](recording.md), section "An attribute with several values"). `core` computes no trial merge.

The Provider fields below are UNVERIFIED; backlog item B25 of [`story-map.md`](../../project/story-map.md) verifies the fields before the merge conflict state gets a release.

| Provider | Field of the merge conflict state | Conflicting files |
|---|---|---|
| GitHub | `mergeable: false` and `mergeable_state: "dirty"` | No API returns the conflicting files. |
| GitLab | `has_conflicts: true` and `detailed_merge_status: "conflict"` | `GET /projects/:id/merge_requests/:iid/conflicts` returns the conflicting files. |

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds the GitLab Change Request `!214` of ITS Source S with no Fact `has conflicts`. On 2026-11-22 a Commit lands on the target Ref `main` that conflicts with `!214` in `src/Main.kt`. | Indexing Run R9 reads on 2026-11-22T10:00Z `!214` with `has_conflicts: true`, and `/conflicts` returns `src/Main.kt`. | The store appends the Observed facts (S, `!214`, `has conflicts`, `yes`, 2026-11-22T10:00Z, Observed) and (S, `!214`, `conflicting file[src/Main.kt]`, `yes`, 2026-11-22T10:00Z, Observed). |
| 2 | The store holds the GitHub Change Request `#215` of ITS Source G with no Fact `has conflicts`. On 2026-11-22 a Commit lands on the target Ref `main` that conflicts with `#215` in `src/Main.kt`. | Indexing Run R9 reads on 2026-11-22T10:00Z `#215` with `mergeable: false` and `mergeable_state: "dirty"`. | The store appends the Observed fact (G, `#215`, `has conflicts`, `yes`, 2026-11-22T10:00Z, Observed) and no Fact `conflicting file`, because GitHub names no conflicting file. |
| 3 | The store holds the Observed fact (S, `!214`, `conflicting file[src/Main.kt]`, `yes`, …) of row 1. The author of `!214` resolves the conflict. | Indexing Run R10 reads on 2026-11-23T10:00Z `!214` with `has_conflicts: false`, and `/conflicts` returns no file. | The store appends the Observed facts (S, `!214`, `has conflicts`, `no`, 2026-11-23T10:00Z, Observed) and (S, `!214`, `conflicting file[src/Main.kt]`, ∅, 2026-11-23T10:00Z, Observed). |

Rejected for now: a trial merge that `core` computes through a port, because a trial merge needs the full trees of both sides and the head Refs of every Change Request, such as `refs/pull/215/head` of GitHub, in a VCS Source, while the store holds only the Blobs of the File changes.

Undecided: the conflicting files of a GitHub Change Request; the trigger is the first view of use case TL1 of [`use-cases.md`](../use-cases.md) that lists the conflicting files for a Project with a GitHub ITS Source.

## Milestone and Sprint

Decision (Product Owner, 2026-11-21): a Milestone and a Sprint are two kinds of entity. A Milestone is a named target with a due date, such as a release; a Sprint is one fixed period of a cadence in which a team works on Issues. An Issue has the Link "targets" to at most the Milestones that the Provider allows, and the Link "planned in" to each Sprint that the Provider names for the Issue ([`recording.md`](recording.md), section "An attribute with several values"). PM1 of [`use-cases.md`](../use-cases.md), "How many Issues does each sprint hold", reads the Links "planned in" to the Sprints, and counts a GitLab Issue that also targets a Milestone once.

| Provider concept | Kind of entity |
|---|---|
| GitHub milestone | Milestone |
| GitLab milestone | Milestone |
| GitLab iteration | Sprint |
| Jira sprint | Sprint |
| Jira fix version | Proposal: Milestone. Undecided: whether a Jira fix version is a Milestone or a release of its own; the trigger is the first use case that reads Jira fix versions. |

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds GitLab Issue `#12` of ITS Source S with no Link "targets" and no Link "planned in". | Indexing Run R7 reads `#12` in the milestone `v2.0` (id `311`, due 2026-12-31) and in the iteration "Sprint 47" (id `5047`, 2026-11-17 to 2026-11-30). | The store appends the Milestone (S, `311`), the Sprint (S, `5047`), the Link `targets[Milestone 311]` `yes` and the Link `planned in[Sprint 5047]` `yes` of `#12`. |
| 2 | Jira Issue `SHOP-123` of Jira ITS Source J has the Link `planned in[Sprint 4711]` `yes`. | Indexing Run R9 reads changelog entry `10080`, which moves `SHOP-123` from sprint `4711` to sprint `4712` from 2026-11-28T17:00Z. | The store appends the Sprint (J, `4712`) if the store does not hold the Sprint, and the Reported facts `planned in[Sprint 4711]` ∅ and `planned in[Sprint 4712]` `yes` of `SHOP-123` from 2026-11-28T17:00Z with the Provider's own id `10080`. |

Rejected: one kind of entity for milestones, iterations and sprints, because a GitLab Issue is in one milestone and one iteration at the same time, so "the period of `#12`" would have two answers and PM1 would count `#12` twice.

## Label

Decision (Product Owner, 2026-11-20): a label is an entity, the Label, keyed by its Source and its name, because an Indexing Run reads the labels of a Source as items and stores every Provider attribute of a label, such as the color `d73a4a` and the description "Something isn't working" of the GitHub label "bug". The key uses the name, not the Provider's own id of the label, because a GitHub `labeled` event names the label and, UNVERIFIED, carries no id of the label. A Jira label is a Label with no attribute but its name.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds no Label of GitHub ITS Source G. | The full Indexing Run R7 reads the label "bug" of G with the color `d73a4a` and the description "Something isn't working". | The store appends the Label (G, `bug`) with one Observed fact per Provider attribute: color `d73a4a` and description "Something isn't working". |
| 2 | The store holds the Label (G, `bug`) of row 1, and GitHub Issue `#12` of G has the label "bug". On 2026-11-10 a maintainer renames "bug" to "defect" on GitHub. | The full Indexing Run R8 reads on 2026-11-11T10:00Z the labels of G and finds "defect" but not "bug". | The store appends the Label (G, `defect`) with its Facts, and `core` appends (G, Label `bug`, present, `no`, 2026-11-11T10:00Z, Observed). Every earlier Fact `labelled[Label bug]` of `#12` stays. |

Undecided: whether `core` derives a Link "renamed to" from the Label (G, `bug`) to the Label (G, `defect`), as `core` derives the Link "renamed to" between two Files; the trigger is the first use case that counts Issues per label across a rename.

## Deviations from the Legacy backend

Decision (Product Owner, 2026-12-02): the rows below are the accepted differences between the Legacy mount and the old backend for the tracked work, on the GitHub data of the parity image ([`vision.md`](../../project/vision.md), constraint C4). The parity harness reads them from a file in `driving/legacy/src/test/resources`. [`old-backend.md`](../../research/old-backend.md) holds the evidence, with section numbers, for every row. The id of an `Issue` is an opaque ArangoDB `_key` in the old backend and the entity's own key in the new model, so the parity test compares it by consistency, not by value ([`vcs.md`](vcs.md), section "Deviations from the Legacy backend"; [`old-backend.md`](../../research/old-backend.md), §5.1).

| Field | The accepted difference | Evidence |
|---|---|---|
| `mergeRequest.id` | The old value is the Provider node id (a GitHub node id such as `PR_kwDO…`), not an ArangoDB `_key`. The new model stores the Provider node id and answers with it. | [`old-backend.md`](../../research/old-backend.md), §5.1 |
| `mergeRequest.sourceBranch` and `mergeRequest.targetBranch` | The old indexers store neither value, so the old answer is `null`. The Legacy mount answers `null`. | [`old-backend.md`](../../research/old-backend.md), §5 claim 8 |
| `issue.notes` and `mergeRequest.notes` | The old GitHub indexer reads no comment, so the old answer is an empty list. The Legacy mount answers an empty list for the GitHub data. | [`old-backend.md`](../../research/old-backend.md), §5 claim 7 |

Out of the parity scope, proven instead by the provider contract suite (decision of 2026-12-02, constraint C4: the parity image is GitHub-only). The old-backend behaviour stays recorded in [`old-backend.md`](../../research/old-backend.md), §5 claims 9 and 10 and §7:

- Commits and closed issues of a GitLab merge request are empty ("Currently only works for GitHub" in the old `binocular.ts`); the old `mergeRequest` type carries neither field.
- `closedAt` of a GitLab issue is parsed from a System Note that names a commit, else `null`. On the GitHub data it is instead non-null for every closed issue and null for every open issue, and cannot come from notes, because the notes collection is empty.

## Created, closed and updated time, and the web URL

Proposal (LEG-2, [ADR 0011](../../adr/0011-canonical-attribute-names-for-the-missing-fields.md)): an Issue and a Change Request each get the four Canonical attributes `created time`, `closed time`, `updated time` and `web URL`; a Note gets `created time` and `updated time`. A Change Request also gets `source Ref` and `target Ref`, named `Ref` and not "branch" to use the domain term Ref ([`CONTEXT.md`](../../../CONTEXT.md), term Ref) rather than provider-specific field names, fixing the names for the v1.0 indexers while the Legacy mount keeps answering `null` (section "Deviations from the Legacy backend"). The value type of `created time`, `closed time` and `updated time` is a `Point in time`, and `web URL`, `source Ref` and `target Ref` are `Text` ([ADR 0011](../../adr/0011-canonical-attribute-names-for-the-missing-fields.md), rule 5; [`recording.md`](recording.md), section "Encoding a value for its digest"). This section is UNVERIFIED until the contributors of `core`, `gix`, GitHub and GitLab approve the names (LEG-2, "Done when").

| Kind of entity | Canonical attribute | Provider event that changes it, GitHub | Provider event that changes it, GitLab |
|---|---|---|---|
| Issue | `created time` | none (the Reported fact carries the Issue's own id as its statement id and comes from the Issue's own `created_at`) | none (the Issue's own id as statement id, from `created_at`) |
| Issue | `closed time` | the issue event `closed` (sets `closed time` to the event timestamp; the `reopened` event sets it to `∅`); on direct read from `closed_at` | the resource state event `closed` (the `reopened` event sets it to `∅`); on direct read from `closed_at` |
| Issue | `updated time` | none: an Observed fact from the Issue's own `updated_at` at each read | none: an Observed fact from the Issue's own `updated_at` |
| Issue | `web URL` | none: an Observed fact from the Issue's own `html_url` | none: an Observed fact from the Issue's own `web_url` |
| Change Request | `created time` | none (the Reported fact carries the pull request's own id as its statement id, from `created_at`) | none (the merge request's own id as statement id, from `created_at`) |
| Change Request | `closed time` | the pull request event `closed` (covers both closed and merged; the `reopened` event sets it to `∅`); on direct read from `closed_at` | the resource state event `closed` or `merged` (the `reopened` event sets it to `∅`); on direct read from `closed_at` or `merged_at` |
| Change Request | `updated time` | none: an Observed fact from the pull request's own `updated_at` | none: an Observed fact from the merge request's own `updated_at` |
| Change Request | `web URL` | none: an Observed fact from the pull request's own `html_url` | none: an Observed fact from the merge request's own `web_url` |
| Change Request | `source Ref` | none: an Observed fact from the pull request's own `head.ref` | none: an Observed fact from the merge request's own `source_branch` |
| Change Request | `target Ref` | none: an Observed fact from the pull request's own `base.ref` | none: an Observed fact from the merge request's own `target_branch` |
| Note | `created time` | none (the Reported fact carries the comment's own id as its statement id, from `created_at`) | none (the note's own id as statement id, from `created_at`) |
| Note | `updated time` | none: an Observed fact from the comment's own `updated_at` | none: an Observed fact from the note's own `updated_at` |

Not included (LEG-2): reading these attributes from a Provider, and the mapping to the old GraphQL fields of the Legacy mount; both stay for the Indexing Run and the Legacy mount work that follows the name decision.

## Invariants

The invariants of the domain area. The numbers are the numbers of the index in [`domain-model.md`](../domain-model.md), section "Invariants", which also defines the columns.

| # | Rule | Owner of the rule | Where Binocular enforces the rule | Test that proves the rule |
|---|---|---|---|---|
| 14 | Every value of the Status category of a Project belongs to each grouping that a derived value of the Project reads, or the answer of the derived value names the missing value. | Section "Issue and Status category" | `core` rule | `core` unit test: the Operator adds "released" to the Status category and to no grouping, and the answer names "released". |
