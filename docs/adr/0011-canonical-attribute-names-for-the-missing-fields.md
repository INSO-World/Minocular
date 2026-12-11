---
status: proposed
---

# Canonical attribute names for the fields the 23 Legacy queries need

LEG-2 of [`kickoff.md`](../project/kickoff.md): `core`, the indexers and the Legacy mount must use one name for each Canonical attribute, because a name is part of the Fact identity ([`recording.md`](../architecture/domains/recording.md), section "Fact identity"), and changing a name after the first Indexing Run means every stored Fact of that name becomes unreadable. The 23 GraphQL queries of `binocular-frontend-new` that the Legacy mount must answer (constraint C2 of [`vision.md`](../project/vision.md)) read the attributes below, and the classes of `core` do not have them yet: the created, closed and updated time and the web URL of an Issue; the same four plus the source Ref and the target Ref of a Change Request; the created and updated time of a Note; the web URL of an Account; the created, updated, started, finished and committed time and the duration of a Pipeline Run; the stage, created time and finished time of a Pipeline Job; the web URL of a Commit and of a File, which follows from the web URL of the Source.

## Decision

Decision (Proposal, pending the approval of the contributors of `core`, `gix`, GitHub and GitLab, LEG-2 "Done when"): each domain area names its own missing attributes next to its existing decisions, and this ADR only indexes where each name lives and states the one rule that holds across all of them.

| # | Rule | Where it holds |
|---|---|---|
| 1 | A time attribute is named `<word> time`, lower case, never `<word>At` or `<word>_at`, because the table "Entities at a glance" of [`domain-model.md`](../architecture/domain-model.md) already names every other time this way, such as `author date` and `committer date`; "date" stays reserved for a Commit, and every other point in time is a "time". | [`its.md`](../architecture/domains/its.md), section "Created, closed and updated time, and the web URL"; [`ci.md`](../architecture/domains/ci.md), section "Created, updated, started, finished and committed time, and the duration" |
| 2 | A link to a web page is named `web URL`, never `url`, `html_url` or `web_url`, so that the Commit's `web URL` ([`vcs.md`](../architecture/domains/vcs.md), section "Web URL of a Commit and a File") and the Account's `web URL` ([`accounts.md`](../architecture/domains/accounts.md), section "Web URL of an Account") use the same word as the Issue's and the Change Request's `web URL`. | [`its.md`](../architecture/domains/its.md); [`vcs.md`](../architecture/domains/vcs.md); [`accounts.md`](../architecture/domains/accounts.md) |
| 3 | The two ends of a Change Request are named `source Ref` and `target Ref`, never "branch", because a Change Request may point at a tag as well as at a branch, and `CONTEXT.md` lists "Branch" under `_Avoid_` for the term Ref. | [`its.md`](../architecture/domains/its.md), section "Created, closed and updated time, and the web URL" |
| 4 | Every name in this decision is a Canonical attribute of [`domain-model.md`](../architecture/domain-model.md), so `core` defines one constant for the name next to the class of its entity, as [ADR 0008](./0008-entity-classes-and-the-iid.md), decision 2, requires for every property that a class gains. `Issue`, `ChangeRequest`, `Note`, `Account`, `PipelineRun`, `PipelineJob`, `Commit` and `File` already exist, but [ADR 0008](./0008-entity-classes-and-the-iid.md), "Consequences", holds no property or constant for a Canonical attribute until the first feature builds the class from the Facts of that attribute; LEG-2 excludes that feature ("Not included": new properties in the entity classes, reading the attributes from a Provider). This ADR therefore creates no constant by itself. | `core`, in the feature that first reads each attribute from a Provider |

## Considered options

- **Rejected: free-text names such as "created at" or "createdAt", copied from one Provider's own field.** A Provider field name is a Provider attribute, not a Canonical attribute ([`CONTEXT.md`](../../CONTEXT.md), term Canonical attribute); copying GitHub's `created_at` verbatim would hide that GitLab's own field has a different shape and would mix Provider wording into the domain model.
- **Rejected: one Provider event per changed attribute for every row, before the indexers exist.** LEG-2 excludes reading the attributes from a Provider ("Not included"); the Provider event column names only the event that changes the attribute, as evidence for the chosen name, not an implementation.

## Consequences

- A later rename of one of these Canonical attributes, after the first full Indexing Run against a real store, needs a migration that rewrites every Fact of the old name, because the name is part of the Fact identity; this ADR fixes the names before that cost exists.
- `facts-by-example.md` of `gix` ([`indexer/git/gix/docs/facts-by-example.md`](../../indexer/git/gix/docs/facts-by-example.md)) must use the same spelling as the row "Commit" of `domain-model.md`, including the new `web URL`, so that a reviewer can check the two docs against each other mechanically.
- The status of this ADR stays `proposed` until the contributors named in LEG-2 approve the names in the pull request that adds this ADR; a reviewer who disagrees with one name comments on the row of the owning domain-area doc, not on this ADR, because this ADR restates no decision of its own (rule 6 of [`docs/AGENTS.md`](../AGENTS.md)).
