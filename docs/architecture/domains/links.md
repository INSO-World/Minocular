# Links

> Domain area `links` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), Mention, Link, Link type, External reference. Ports ([`ports.md`](../ports.md)): `MentionFinder` and the read ports `LinkReader` and `MentionReader`. The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `links` describes how `core` connects entities across Sources and Source kinds: Links, Mentions and External references.

## Link types

Decision (Product Owner, 2026-11-20): every Link has a Link type. An Indexing Run stores the Provider link type as the Provider names it, such as `jira:Blocks`, and `core` interprets only Canonical link types, which Attribute mappings yield, as for attributes ([`recording.md`](recording.md), section "Attributes: open capture, closed interpretation"). The Attribute mappings that Binocular ships for Jira cover only the link types that Jira itself ships: Blocks, Cloners, Duplicate and Relates. Every link type that one Jira instance or one team defines, such as "Is caused by", belongs to the mappings of the Source, because Binocular cannot know how a team uses its Jira.

A Link is stored in one direction and read in both directions. Example: the Fact `(Issue SHOP-99, blocks, Issue SHOP-123)` answers both "what does `SHOP-99` block" and "what blocks `SHOP-123`".

Decision (Product Owner, 2026-11-20): the Attribute mappings of one Source are configuration that the Operator writes, such as `jira:Is caused by` to the Canonical link type caused by, and need no build. A module of code is needed only for a mapping that needs logic, such as a custom field whose JSON value yields several Canonical attributes. The rule holds for every Provider, for example for the scoped labels of GitLab.

Decision (Product Owner, 2026-11-20): the Canonical link types are closes, contains, runs for, mentions, blocks, duplicates, relates to, renamed to, authored by, changed in, labelled, assigned to, part of, result of, targets, planned in, of, on, points at, old content and new content (labelled and assigned to added on 2026-11-20 by [`recording.md`](recording.md), section "An attribute with several values", and [`its.md`](its.md), section "Label"; part of added on 2026-11-21 by [`ci.md`](ci.md), section "Pipeline Run and Pipeline Job"; result of added on 2026-11-21 by [`ci.md`](ci.md), section "Test case and Test result"; targets and planned in added on 2026-11-21 by [`its.md`](its.md), section "Milestone and Sprint"; of, on, points at, old content and new content added on 2026-11-30, because [`domain-model.md`](../domain-model.md), section "Entities at a glance", draws each of the five as a Link). A new Canonical link type is a change of the domain model in this file.

## Mention

Decision (Product Owner, 2026-11-21; [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "Mentions"): a Mention is not a Fact. The store holds the text as the Source states the text, such as the message of a Commit, and `core` finds the Mentions in the stored text through the port `MentionFinder` of each ITS Source of the Project ([`ports.md`](../ports.md)) whenever `core` rebuilds the Links. A Link that the Provider itself reports, such as a GitHub "cross-referenced" event, stays a Reported fact.

Decision (2026-11-23, [`2026-11-23-concept-review.md`](../../review/2026-11-23-concept-review.md), decisions 11a, 11b and 4c):

1. A Mention yields a Link of the Link type `mentions` from the entity whose text holds the Mention to the target of the Mention, and the Link keeps the keyword in front of the Mention, such as `fixes`, as an attribute. The Link type `closes` comes only from a Provider that reports the closing, such as a GitHub `closed` event with a `commit_id` or the GitLab "closed by" relation of a Merge Request.
2. The GitHub `MentionFinder` yields the target "number n of the ITS Source S", and `core` resolves the target to the Issue (S, `#n`) or to the Change Request (S, `#n`), whichever of the two the store holds, because GitHub numbers Issues and Pull Requests in one sequence. The GitLab `MentionFinder` yields `#n` as the Issue (S, `#n`) and `!n` as the Change Request (S, `!n`).
3. The Link projection keeps each unresolved Link with its target key, such as (S, `#12`) or a URL, and `core` resolves the unresolved Links of a target key in the Rebuild of the Indexing Run that appends the target ([`ports.md`](../ports.md), row `FactLog`; [`indexing.md`](indexing.md), section "Rebuild").

Undecided: how `core` resolves `#n` in a Project with two GitHub or GitLab ITS Sources (goal G18 of [`vision.md`](../../project/vision.md)); the first such Project settles the rule.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | Project P declares the VCS Source V and the GitLab ITS Source S. The store holds no Commit `abc123` and no Issue `#12`. | Indexing Run R7 reads on 2026-11-20 the Commit `abc123` of V with the message "fixes #12 and SHOP-123". | The store appends the Commit `abc123` with its message and no Fact about a Mention. In the Rebuild of R7, `core` finds the Mention "#12" through the `MentionFinder` of S; the store holds no Issue `#12` of S, so the Link `mentions` with the keyword `fixes` from `abc123` to (S, `#12`) is an unresolved Link ([ADR 0005](../../adr/0005-index-window-and-reset.md)). |
| 2 | The store holds the Commit `abc123` of row 1 and no Issue `#12`. | Indexing Run R8 reads on 2026-11-21 the Issue `#12` of S. | In the Rebuild of R8, `core` resolves the unresolved Link `mentions` of the target (S, `#12`) from `abc123` to the Issue (S, `#12`). |
| 3 | The store holds the Commit `abc123` of row 1 with the message "fixes #12 and SHOP-123". On 2026-12-01 the Operator adds the Jira ITS Source J with the Jira project key `SHOP` to P and starts `app`. | Indexing Run R9 reads the Issue `SHOP-123` of J; no Indexing Run reads V. | At the start, `app` starts a Rebuild on its own of every entity of P, because the ITS Sources of P changed the configuration fingerprint of P; the Rebuild finds the Mention "SHOP-123" in the stored message of `abc123` through the `MentionFinder` of J and keeps the unresolved Link to (J, `SHOP-123`). In the Rebuild of R9, `core` resolves the Link `mentions` from `abc123` to the Issue (J, `SHOP-123`), without a VCS Indexing Run. |

Rejected: Mentions as Facts that the adapter finds at index time, because git states the message and not the Mention, and a Mention in a Provider syntax that the Project gains later, as in row 3, would need a new VCS Indexing Run.

## External reference

Decision (Product Owner, 2026-11-20): a Link points where the Provider points it, also outside the Project. A target that no Source of the Project holds is an External reference, keyed by its URL. When a Source of the Project holds the target, `core` resolves the External reference to the entity, in whichever order the Sources are indexed ([ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), decision "Linking is rule-based and spans all Source kinds"). Example: the Jira Issue `SHOP-123` has a remote link to `https://gitlab.example.org/team/app/-/issues/12`. While the GitLab project `team/app` is no Source of the Project, the Link points at the External reference with that URL; once the Project declares `team/app` as its GitLab ITS Source S, `core` resolves the Link to the Issue (Source S, `#12`).
