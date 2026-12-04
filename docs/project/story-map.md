# Story map

This file owns the story map and the rough backlog. The vision is in [`vision.md`](./vision.md), the stakeholders are in [`stakeholders.md`](./stakeholders.md), and the releases are in [`roadmap.md`](./roadmap.md).

Proposal: the product team accepts this story map. The activities are a draft for the whole product. Only the Pseudonymization epic is filled in. The backbone and the backlog of the steps R1 to R4 of v1.0 and of the releases v1.1, v1.2, v2.0, v2.1, v2.2 and v3.0 of [`roadmap.md`](./roadmap.md) come from the story-mapping session that follows the review rounds of 2026-11-14 ([`vision.md`](./vision.md)).

## Activities

The activities are the backbone of the story map, in the order a stakeholder meets them.

| # | Activity | Stakeholders | User tasks | Status |
|---|---|---|---|---|
| A1 | Set up a Project | Operator | Declare a Project and its Sources in configuration. | Undecided: the user tasks, settled in the story-mapping session. |
| A2 | Index the Sources | Operator, Researcher | Start, follow and cancel an Indexing Run against the APIs of the Providers from v1.0, and against a GitLab archive from v1.2. | Undecided: the user tasks, settled in the story-mapping session. |
| A3 | Query the data | Tutor, Software engineer, Researcher | Read the data through `binocular-frontend-new` on the Legacy mount from v1.0, and read Facts, Links, Current state and Ownership through the designed query contract from v2.0. | Undecided: the user tasks, settled in the story-mapping session. |
| A4 | Ask an agent | Agent user | Let an agent host query a Project through the `mcp` mount. | Pseudonymization epic E1, part E1.1, in v2.0. |
| A5 | Export data | Researcher, Demo presenter | Export a Project's data as a Legacy export, from v1.1. | Pseudonymization epic E1, part E1.2, in v2.2. |
| A6 | Present a demo | Demo presenter, Tutor | Show a Project's data live through `binocular-frontend-new` on the Legacy mount, or on the demo page built from a Legacy export. | Pseudonymization epic E1, part E1.3, in v2.2. |
| A7 | Monitor the current state of a Project | Technical lead, Project manager | Proposal: see the chain from a Commit to its Change Requests, Issues and Pipeline Runs, whether the build of a Commit has finished, which test failed or is flaky, why the test suite got slower, whether a Change Request has merge conflicts, the quality gate result of a Commit, the tickets of the internal and the customer tracker, and who works on what; refresh the data by starting an Indexing Run from the IDE. | Undecided: the user tasks, settled in the story-mapping session after the research of [`information-needs.md`](../research/information-needs.md). |

## Epic E1: Pseudonymization

The decisions behind epic E1 are in [ADR 0006](../adr/0006-pseudonymization-layer.md). Proposal ([`vision.md`](./vision.md), goal G11): part E1.1 of epic E1 belongs to release v2.0, and parts E1.2 and E1.3 belong to release v2.2 of [`roadmap.md`](./roadmap.md). Backlog item B13 is the exception: the contributors settle backlog item B13 with the data model, before the first line of code ([`vision.md`](./vision.md), constraint C1), because Facts are immutable.

Parked: backlog items B1 and B14 get no work before v2.0 ([`vision.md`](./vision.md), section "Data protection").

Quality requirement of epic E1: the Indexing Run must not depend on the Pseudonymization layer. A test runs one Indexing Run with every Pseudonymization switch on and one with every switch off. The test compares the stored Facts.

| Part of E1 | Activity | Release | What the part delivers |
|---|---|---|---|
| E1.1 | A4 Ask an agent | v2.0 | The Pseudonymization layer in `core`, the Pseudonymization key, and the Pseudonymization switch of the `mcp` mount. |
| E1.2 | A5 Export data | v2.2 | The Pseudonymization switch of the Legacy export, so that a Legacy export writes Pseudonyms or real names. |
| E1.3 | A6 Present a demo | v2.2 | The Pseudonymization switch of the Legacy mount and the Pseudonymization switch of the `web` mount. |

## Rough backlog

Each item becomes one GitHub issue after the product team reviews this list. Each item then takes the issue id for its commit titles ([`engineering-practices.md`](./engineering-practices.md)).

| # | Backlog item | Epic, part | Depends on |
|---|---|---|---|
| B1 | Data protection reviews the three guarantees of ADR 0006. Parked until v2.0. | E1, before E1.1 | none |
| B2 | The domain model marks the identifying attributes of every entity. | E1, E1.1 | the domain model (G1 in [`kickoff.md`](./kickoff.md)) |
| B3 | `core` derives each Pseudonym from the Account and the Pseudonymization key with a keyed hash. | E1, E1.1 | B2 |
| B4 | `core` provides the Pseudonymization layer as a read-side decorator of the read ports. | E1, E1.1 | B2, B3 |
| B5 | `app` reads the Pseudonymization key from Binocular's configuration. Without the key, `app` refuses to start `serve` when the Pseudonymization switch of any mount is on, and refuses to run the export when the export's switch is on (ADR 0006). | E1, E1.1 | B3 |
| B6 | A one-shot CLI command generates a new Pseudonymization key. | E1, E1.1 | B5 |
| B7 | The `graphql` engine of a pseudonymized mount rejects filters on identifying attributes and accepts Pseudonyms as filter values. | E1, E1.1 | B4 |
| B8 | The Pseudonymization layer replaces commit trailers and `@mentions` that point at a known Account. | E1, E1.1 | B4 |
| B9 | The `mcp` mount gets its Pseudonymization switch, on by default. | E1, E1.1 | B4, B5, B7 |
| B10 | A test proves that the Indexing Run stores the same Facts with every Pseudonymization switch on or off. | E1, E1.1 | B4 |
| B11 | The Legacy export gets its Pseudonymization switch, on by default, and reads through the read ports. | E1, E1.2 | B4, B5 |
| B12 | The `web` mount gets its Pseudonymization switch, on by default. | E1, E1.3 | B4, B5, B7 |
| B16 | The Legacy mount gets its Pseudonymization switch, on by default. | E1, E1.3 | B4, B5 |
| B13 | The product team decides whether Facts keep identifying attributes or refer to Accounts by key, and whether Binocular stores each Pseudonym next to its Account. Settled on 2026-11-20: a Reset deletes the Accounts of the Project, because an Account belongs to one Project ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "entity identity"). Settled on 2026-11-20 ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "entity identity"): for ITS and CI, only the Account holds identifying attributes; for git, a Commit holds the author as written, and `core` derives the git Account. Open: whether Binocular stores each Pseudonym next to its Account. | E1, before the first line of code (constraint C1) | internal discussion |
| B14 | Data protection decides on erasure of a data subject's identifying attributes. Parked until v2.0. | E1, before E1.2 | B1 |
| B15 | The product team decides the exact Pseudonym format. | E1, before E1.1 | B3 |
| B17 | The product team decides whether Binocular offers analysis across Projects, and in which release ([`vision.md`](./vision.md), non-goal N7). | none | none |
| B18 | The product team names the five questions that an agent host answers in the done criteria of v2.0 ([`roadmap.md`](./roadmap.md), row v2.0). | E1, before the planning of v2.0 | the story-mapping session |
| B19 | The product team settles the priority of the Technical lead and of the Project manager next to the Tutor and the Software engineer ([`stakeholders.md`](./stakeholders.md)), from the research of [`information-needs.md`](../research/information-needs.md). | A7, before the planning of v2.0 | the research of `information-needs.md` |
| B20 | The product team decides how a consumer starts an Indexing Run, and whether non-goal N9 holds for the CI Source kind ([`roadmap.md`](./roadmap.md), deferred decision "Freshness of the data for operative roles"). Decision (Product Owner, 2026-11-19) for how a consumer starts an Indexing Run: a command endpoint next to the query contract ([`use-cases.md`](../architecture/use-cases.md)). | A7, before v2.1 | B19 |
| B21 | The contributors read the Provider APIs of Sonar and propose the data model of the QA Source kind ([`vision.md`](./vision.md), goal G16). | A7, after v1.0 | the domain model (G1 in [`kickoff.md`](./kickoff.md)) |
| B22 | The contributors propose the data model of the test results of Pipeline Runs, including flaky tests and the run time of tests over time, and measure the Fact volume on a large Project ([`vision.md`](./vision.md), goal G17). | A7, after v1.0 | the domain model (G1 in [`kickoff.md`](./kickoff.md)) |
| B23 | The contributors propose the Jira ITS Provider and the Link between a Jira ticket and the GitLab Issue that a synchronisation created ([`vision.md`](./vision.md), goal G18). | A7, after v1.0 | the domain model (G1 in [`kickoff.md`](./kickoff.md)) |
| B24 | The product team decides which Reader sees which Source of a Project that holds an internal and a customer ITS Source ([`roadmap.md`](./roadmap.md), deferred decision "Visibility per Source"). | A7, before a Reader who is not a team member reads such a Project | B23 |
| B25 | The contributors verify the fields that GitHub and GitLab report for the merge state of a Change Request against the Facts that [`its.md`](../architecture/domains/its.md), section "Merge conflict state of a Change Request", fixes ([`roadmap.md`](./roadmap.md), deferred decision "Merge state of Change Requests"). | A7, after v1.0 | the domain model (G1 in [`kickoff.md`](./kickoff.md)) |
| B26 | The product team compares an agent that calls several Provider MCP servers live with an agent that reads the `mcp` mount of the backend, on the five questions of backlog item B18, and records the tokens used and the wrong answers ([`vision.md`](./vision.md), section "Alternatives considered"). | A4, before the announcement of v2.0 | B18 |
| B27 | The product team decides whether an MCP server inside IntelliJ and Visual Studio Code replaces the IntelliJ plugin for the Technical lead ([`roadmap.md`](./roadmap.md), deferred decision "IntelliJ plugin requirements"). | A7, before v2.1 | B19 |
