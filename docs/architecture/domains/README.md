# Domain areas

Binocular has one bounded context, in `core` ([ADR 0001](../../adr/0001-hexagonal-architecture-single-core.md)). A **domain area** is one part of the domain model of `core`: a group of glossary terms of [`CONTEXT.md`](../../../CONTEXT.md), the rules over those terms, and the ports of [`ports.md`](../ports.md) that carry their data. A domain area is not a Maven module; the Maven modules are listed in [`modules.md`](../modules.md). Each domain area has one file `<area>.md` in this folder, laid out as [`_template.md`](_template.md). The parts of the domain model that span the domain areas are in [`domain-model.md`](../domain-model.md). The use cases that read each entity are in [`data-needs.md`](../data-needs.md), table "Elements". The technical shape of the backend is in the [implementation README](../implementation/README.md).

Decision (Product Owner, 2026-11-22): the twelve domain areas and the decision tree below.

## Catalog and decision tree

This table is the only catalog of the domain areas; the Purpose of each `<area>.md` says what the domain area means. Walk the rows from 1 to 14 and stop at the first row that the change answers with yes. When more than one row matches, read the section "Changes across domain areas" below.

| # | Does the change concern … | Domain area |
|---|---|---|
| 1 | which Sources a Project binds, which Provider instance a Source reads, or which Refs count (Ref selection)? | [`project`](project.md) |
| 2 | starting, cancelling, resuming or resetting an Indexing Run, a Rebuild, the Rebuild marker, the Index window, a Checkpoint, a Source state, the As-of time or the Run summary? | [`indexing`](indexing.md) |
| 3 | how a statement of a Source becomes a Fact, the Fact identity, an Attribute mapping or the Current state? | [`recording`](recording.md) |
| 4 | Commits, Files, File changes, Blobs, Refs, the diff hunks or the Ownership? | [`vcs`](vcs.md) |
| 5 | Accounts, or how `core` matches the author of a Commit to an Account? | [`accounts`](accounts.md) |
| 6 | Issues, Change Requests, Notes, Milestones, Sprints, Labels or the Status category? | [`its`](its.md) |
| 7 | Pipeline Runs, Pipeline Jobs, Test cases or Test results? | [`ci`](ci.md) |
| 8 | Quality analyses? | [`qa`](qa.md) |
| 9 | a Link between two entities, a Mention or an External reference? | [`links`](links.md) |
| 10 | who may read the query surface or start an Indexing Run? | [`access`](access.md) |
| 11 | Pseudonyms, Identifying attributes or the Pseudonymization switch? | [`pseudonymization`](pseudonymization.md) |
| 12 | the Legacy mount, the Legacy export, a Parity test or the GitLab archive? | [`compatibility`](compatibility.md) |
| 13 | technology without domain meaning, for example the HTTP mechanics and rate limits of `indexer/http`, an SQL dialect, the output format of the CLI, the binding of configuration properties or the build? | No domain area: the Maven module of [`modules.md`](../modules.md) owns the change, and the [implementation README](../implementation/README.md) names the home of the technical topic. |
| 14 | none of the rows 1 to 13? | A new domain area: a new row in this table and a new `<area>.md` in the same pull request. Do not stretch an existing domain area to fit. |

After the domain area, a contributor finds the Maven modules that the change touches: the header of `<area>.md` names the ports of the domain area, and the column "Implemented by" of [`ports.md`](../ports.md) names the Maven modules that implement each port.

## Changes across domain areas

- The primary domain area is the domain area whose Facts and rules the change alters. The doc of the primary domain area states each new rule.
- Each other domain area that the change touches links to the rule in the doc of the primary domain area and restates nothing ([`write-docs`](../../../.agents/skills/write-docs/SKILL.md), rule 6). Example: "Link a Commit to the Issue that the commit message names as `fixes #12`" has the primary domain area `links`; the docs of `vcs` and `its` link to [`links.md`](links.md), section "Mention".
- A change that alters the rules of two domain areas is split into one pull request per domain area when each part can be merged alone.
- An invariant lives in the doc of the domain area that owns the rule, under the number that the index in [`domain-model.md`](../domain-model.md), section "Invariants", gives the invariant.
