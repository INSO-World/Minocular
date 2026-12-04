# Where does my change go?

This page helps you find the module of a change. The page is a starting point and does not cover every case. When a change fits no row, or fits two rows, a person decides: ask in the issue. Each row comes from the linked doc, and this page adds no rule.

To find the domain area of a rule, use the decision tree in [`domains/README.md`](./domains/README.md). [`modules.md`](./modules.md) owns the list of modules and the arrows between them.

In each table, "Goes in" names the module of the change. "Does not go in" names the module that looks right but is wrong, and says why.

## Domain rules and Provider data

| Change | Goes in | Does not go in, and why |
|---|---|---|
| A rule for the way a statement of a Source becomes a Fact, such as the Fact identity | [`core`](../../core/), domain area `recording` ([`recording.md`](./domains/recording.md)) | An indexer or the store. The store holds no logic ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md)). |
| A rule that links a Commit to an Issue | [`core`](../../core/), domain area `links` ([`links.md`](./domains/links.md)) | An indexer. An indexer only finds the Mentions in a text. `core` makes the Link. |
| The syntax of a Mention, such as `#12` for GitHub | [`indexer/github`](../../indexer/github/) or [`indexer/gitlab`](../../indexer/gitlab/), as the port `MentionFinder` | `core`. The Mention syntax belongs to a Provider, so `core` holds no Mention syntax ([`ports.md`](./ports.md)). |
| A new GitHub field that maps to an attribute of a Change Request | [`indexer/github`](../../indexer/github/), package `mapping` ([`implementation/README.md`](./implementation/README.md), section "Package names") | `core`, because `core` uses no Provider words. Also not `indexer/gitlab`, because an indexer never depends on the indexer of another Provider. |
| The Ownership of a file | [`core`](../../core/), domain area `vcs` ([`vcs.md`](./domains/vcs.md)) | `indexer/git/gix`. `core` computes the Ownership from the diff hunks ([`CONTEXT.md`](../../CONTEXT.md), Ownership). |
| Reading git history, or computing diff hunks | [`indexer/git/gix`](../../indexer/git/gix/), as the ports `VcsSource` and `DiffEngine` | `core`. Everything that touches the outside world is an adapter ([ADR 0001](../adr/0001-hexagonal-architecture-single-core.md)). |
| Proposal (goal G18): a new Provider, for example Jira | A new module in `indexer/`, next to `github` and `gitlab` ([`modules.md`](./modules.md), section "Proposed modules without a pom"). Also one new value in the enum `Provider` of `core` ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "Provider list") | The module of another Provider. There is one module for each Provider. |

## Shared mechanics and Provider login

| Change | Goes in | Does not go in, and why |
|---|---|---|
| Pagination, rate-limit or retry code for HTTP APIs | [`indexer/http`](../../indexer/http/) | `indexer/github` or `indexer/gitlab`. When `github` and `gitlab` both need a piece of code, the code belongs in `indexer/http` ([`modules.md`](./modules.md), decision "One module per Provider"). |
| The login of one Provider, such as the access token | The module of that Provider, for example [`indexer/github`](../../indexer/github/) | `indexer/http`. Authentication, the HTTP client and the rate-limit budget are specific to each Provider ([`modules.md`](./modules.md), decision "One module per Provider"). |

## Stores

| Change | Goes in | Does not go in, and why |
|---|---|---|
| A table, a migration or an SQL statement | [`infrastructure/sql`](../../infrastructure/sql/), in the folder of its SQL dialect ([`implementation/README.md`](./implementation/README.md)) | `core`. `core` is plain Kotlin and holds no database code ([ADR 0001](../adr/0001-hexagonal-architecture-single-core.md)). |
| A rule that decides which Fact is the current one | [`core`](../../core/), domain area `recording` | `infrastructure/sql`. A store that builds the Current state writes the rule twice, and the stores can differ ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md)). |
| Reading data from the old ArangoDB store | [`infrastructure/arangodb`](../../infrastructure/arangodb/), through the read ports only | A change that appends Facts to ArangoDB. No Indexing Run appends Facts to ArangoDB ([`modules.md`](./modules.md), decision "ArangoDB is deprecated and read-only"). |

## Queries, commands and the old frontend

| Change | Goes in | Does not go in, and why |
|---|---|---|
| A new field of the designed query contract, which is the GraphQL schema | [`driving/graphql`](../../driving/graphql/) | `driving/web` or `driving/mcp`. They mount the contract and own no schema ([ADR 0003](../adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md)). |
| The HTTP route `/graphql`, or the MCP wiring of the contract | [`driving/web`](../../driving/web/) or [`driving/mcp`](../../driving/mcp/) | `driving/graphql`. The module has no transport ([ADR 0003](../adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md)). |
| Proposal (constraint C3): a field that `binocular-frontend-new` already reads from the old backend | [`driving/legacy`](../../driving/legacy/) | `driving/graphql`. The frozen schema is not the designed query contract and must not shape the data model ([`modules.md`](./modules.md), decision "One query surface"). |
| Proposal (constraint C3): a new feature for any consumer | [`driving/graphql`](../../driving/graphql/), as part of the designed query contract | `driving/legacy`. The frozen schema gains no field and loses no field ([`vision.md`](../project/vision.md), constraint C3). |
| A rule for when a run starts, is rejected or resets | [`core`](../../core/), domain area `indexing` ([`indexing.md`](./domains/indexing.md)) | `driving/cli`. A driving adapter parses input, calls a port and shows the result ([ADR 0001](../adr/0001-hexagonal-architecture-single-core.md)). |

## Wiring, logging and tests

| Change | Goes in | Does not go in, and why |
|---|---|---|
| A configuration property that only one adapter uses | The package `config` of that adapter, with an entry in its metadata file ([`implementation/README.md`](./implementation/README.md), section "Configuration properties") | `app`, or a read of the setting outside the package `config`. A setting has one path ([`implementation/README.md`](./implementation/README.md), section "Configuration properties"). |
| A configuration property that `core` or more than one module uses | [`app`](../../app/), package `config`, with an entry in its metadata file ([`implementation/README.md`](./implementation/README.md), section "Configuration properties") | `core`. `core` reads no configuration property ([`core/README.md`](../../core/README.md), rule 4). |
| The wiring of the modules | [`app`](../../app/) | `core`. `app` is the composition root, and `core` uses no framework ([ADR 0001](../adr/0001-hexagonal-architecture-single-core.md)). |
| A log line | A driving adapter or [`app`](../../app/) | `core`. `core` does not log. `core` reports progress, warnings and failures in the run snapshot and the Run summary. |
| A contract test for a port | [`core-testkit`](../../core-testkit/) | The tests of one adapter. A behaviour that only one Provider or one store has gets its own test in the module of that adapter ([`engineering-practices.md`](../project/engineering-practices.md), section "Testing"). |

## When no row fits

A change can need a dependency between two modules that [`modules.md`](./modules.md) does not show. The docs do not allow such a change. Ask in the issue before you write the code.

[`engineering-practices.md`](../project/engineering-practices.md), section "Drift between the docs and the code", says what to do when a doc and the code disagree.
