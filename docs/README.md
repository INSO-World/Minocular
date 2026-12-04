# Binocular documentation

This folder holds the plan, the design and the research of the Binocular backend. Binocular copies software-engineering data from external systems into one store and serves the data read-only ([`vision.md`](./project/vision.md), section "Product boundary"). This page shows what to read first.

## Understand the system (35 minutes)

1. Read the section "Key terms" below (5 minutes).
2. Read [`how-indexing-works.md`](./architecture/how-indexing-works.md) (10 minutes).
3. Read the section "The modules" below, and look at the diagram in [`modules.md`](./architecture/modules.md) (10 minutes).
4. Read the README of one module from the table (5 minutes).
5. Read the page "Facts by example" of one indexer: [`gix`](../indexer/git/gix/docs/facts-by-example.md), [`github`](../indexer/github/docs/facts-by-example.md) or [`gitlab`](../indexer/gitlab/docs/facts-by-example.md). The page shows an answer of a Provider, the Facts, and a second run that only adds Facts (5 minutes).

## Start contributing

1. Clone the repository and run `./mvnw verify`. The build needs Java 25. [`CONTRIBUTING.md`](../CONTRIBUTING.md) lists the first steps.
2. Find the module of your change in [`where-does-my-change-go.md`](./architecture/where-does-my-change-go.md).
3. Read the README of that module.
4. Write the commit message and the pull request title in the format of [`CONTRIBUTING.md`](../CONTRIBUTING.md).

## Follow the decisions

Read the decision documents in this order. Each document holds the detail of its own part.

1. [`vision.md`](./project/vision.md): why Binocular exists, and the goals, constraints and non-goals of Binocular. Every statement in the file comes from the vision round of 2026-11-13 and the review rounds of 2026-11-14. Every statement is a proposal until the Product Owner accepts the statement.
2. [`adr/`](./adr/): ten decisions that cost much to change. The header of each file shows its status, `accepted` or `proposed`.
3. [`2026-11-23-concept-review.md`](./review/2026-11-23-concept-review.md): the concept review of 2026-11-23. The review is deprecated, and the owning docs hold each decision of the review. Other docs cite the decisions of the review by number, for example "decision 6b".
4. [`roadmap.md`](./project/roadmap.md), section "Settled by the review meeting of 2026-11-24": what the team settled on 2026-11-24.
5. [`research/`](./research/): the dated evidence behind the decisions. Each file states the date of its research.

## Write and change docs

Invoke the skill `write-docs` before you write or change a doc. [`SKILL.md`](../.agents/skills/write-docs/SKILL.md) holds the writing rules, the STE rules for human-facing files, the rule for where a doc goes and the doc checks. The command `python3 .agents/skills/write-docs/check_docs.py` runs the checks.

## What is in this folder

| Group | Where | Purpose |
|---|---|---|
| Management docs | [`project/`](./project/) (vision, roadmap, stakeholders, story map, pitch, kickoff), [`adr/`](./adr/), [`review/`](./review/) | Learn why Binocular exists, what Binocular must do and what the team decided. |
| Supporting docs | [`architecture/`](./architecture/), [`engineering-practices.md`](./project/engineering-practices.md), [`CONTEXT.md`](../CONTEXT.md) | Learn how Binocular works and how to work on Binocular. |
| Research | [`research/`](./research/) | Check the evidence behind a decision. A research file is a dated record, not a rule. |

Two markers appear in the docs. `Proposal:` means that the team has not accepted the statement. `Undecided:` means that the question is open.

The root [`AGENTS.md`](../AGENTS.md) has a table that names the one home of each kind of fact. Read the table before you add a statement to a doc.

## Key terms

[`CONTEXT.md`](../CONTEXT.md) is the glossary and the one home of each term. The eight terms below come first.

| Term | Meaning |
|---|---|
| Project | A set of Sources that the user says belong to one body of software work. |
| Source | One external system of one Source kind that one Project reads: VCS (version control), ITS (issue tracking) or CI (continuous integration). |
| Provider | The sort of external system, for example git, GitHub or GitLab. |
| Fact | A statement from one Source: one attribute of one entity has one value from one point in time. A stored Fact never changes. |
| Current state | What an entity looks like now. `core` derives the Current state from the Facts and can rebuild the Current state at any time. |
| Indexing Run | One execution that reads new data from some Source kinds of one Project and records the data as Facts. |
| Checkpoint | The position up to which a Source has been read. The next incremental run continues there. |
| Index window | The date range that the stored data of a Project covers. The Index window can also be all history. |

Three more words describe the architecture ([ADR 0001](./adr/0001-hexagonal-architecture-single-core.md)):

- `core` is the one module that holds the domain model, the ports and the use cases. `core` uses no framework.
- A port is an interface that `core` defines. An adapter implements the port or calls the port.
- An adapter is a module outside `core` that connects `core` to the outside world. A driving adapter calls `core`. `core` calls a driven adapter.

## The modules

Each module folder has a README. The README says what the module does, what the module does not do, and where the code of the module goes. [`modules.md`](./architecture/modules.md) owns the list of modules and the arrows between them.

| Module | Kind | What it does |
|---|---|---|
| [`core`](../core/) | core | Holds the domain model, the ports and the use cases. `core` uses no framework. |
| [`core-testkit`](../core-testkit/) | test | Holds the contract tests and the shared fixtures for the ports. Every adapter passes the contract tests of each port that the adapter implements. |
| [`driving`](../driving/) | group | Groups the driving adapters. They call the inbound ports of `core` and hold no logic of their own. |
| [`driving/cli`](../driving/cli/) | driving adapter | Starts, cancels and follows Indexing Runs from the command line. |
| [`driving/graphql`](../driving/graphql/) | driving adapter | Holds the read-only query contract and its engine over the read ports of `core`. The module has no transport. |
| [`driving/mcp`](../driving/mcp/) | driving adapter | Serves the query contract to agent hosts over MCP. |
| [`driving/web`](../driving/web/) | driving adapter | Serves the query contract over HTTP at `/graphql`. |
| [`driving/legacy`](../driving/legacy/) | driving adapter | Serves the frozen GraphQL schema of the old backend at `/graphQl`. Proposal (goal G9): from v1.1 the module also holds the code of the Legacy export. |
| [`indexer`](../indexer/) | group | Groups the driven adapters that read data from Sources. |
| [`indexer/http`](../indexer/http/) | driven adapter | Holds the HTTP mechanics that the Provider indexers share: client setup, pagination, rate limits and retries. |
| [`indexer/git`](../indexer/git/) | group | Groups the git indexer. The git indexer has one implementation, `gix`. |
| [`indexer/git/gix`](../indexer/git/gix/) | driven adapter | Reads git repositories and computes diff hunks. |
| [`indexer/github`](../indexer/github/) | driven adapter | Reads Issues, Change Requests, Notes and Pipeline Runs from GitHub. |
| [`indexer/gitlab`](../indexer/gitlab/) | driven adapter | Reads Issues, Change Requests, Notes and Pipeline Runs from GitLab. |
| [`infrastructure`](../infrastructure/) | group | Groups the driven adapters that store data. They store and map, and they hold no logic. |
| [`infrastructure/sql`](../infrastructure/sql/) | driven adapter | Stores Facts in SQLite. PostgreSQL follows only when SQLite shows a problem. |
| [`infrastructure/arangodb`](../infrastructure/arangodb/) | driven adapter | Reads the old ArangoDB store through the read ports. The module is deprecated and read-only. |
| [`app`](../app/) | composition root | Wires `core` and the adapters together and loads the Project and Source configuration. `app` is the only deployable module. |
