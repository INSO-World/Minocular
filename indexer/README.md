# indexer

`indexer` groups the driven adapters that read data from Sources. The folder holds no code of its own.

## Responsible for

- Holding one module for each way to read data: [`git`](./git/) for git repositories, [`github`](./github/) and [`gitlab`](./gitlab/) for the two Providers.
- Holding [`http`](./http/), the HTTP mechanics that the Provider indexers share.
- The rule `enforce-layer-rules` in `indexer/pom.xml`. The rule applies to every child module.

## Not responsible for

- Storing data. The modules in [`infrastructure`](../infrastructure/) store data.
- Serving data. The modules in [`driving`](../driving/) serve data.
- Rules of the domain belong to [`core`](../core/).

## How it fits in

- Each child implements outbound ports of `core` ([`ports.md`](../docs/architecture/ports.md)).
- A child depends only on `core`. The Provider indexers `github` and `gitlab` also depend on `http`.
- An indexer never depends on another indexer. `github` and `gitlab` share code only through `http` ([`modules.md`](../docs/architecture/modules.md), decision "One module per Provider").
- The git indexer does not use `http`, because git is not HTTP.
- The Maven Enforcer rule `enforce-layer-rules` in `indexer/pom.xml` enforces the dependencies.

```mermaid
flowchart TB
    core["core"]
    http["indexer/http"]
    gix["indexer/git/gix"]
    github["indexer/github"]
    gitlab["indexer/gitlab"]
    http -->|call outcomes| core
    gix -->|VcsSource, DiffEngine| core
    github -->|ItsSource, CiSource, MentionFinder| core
    gitlab -->|ItsSource, CiSource, MentionFinder| core
    github --> http
    gitlab --> http
```

## Where the code goes

- A new Provider is a new module in `indexer/`, next to `github` and `gitlab`. A new Provider also adds one value to `Provider` in `core` ([ADR 0002](../docs/adr/0002-append-only-facts-with-core-projections.md), amendment "Provider list"). Proposal (goals G16 and G18): `indexer/jira` and `indexer/sonar` ([`modules.md`](../docs/architecture/modules.md), section "Proposed modules without a pom").
- HTTP code that two Providers need goes in `http`.
- Code that knows one Provider goes in the module of that Provider.
- A configuration property goes in the module that uses the property, with its config class and its metadata entry ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties").

[`where-does-my-change-go.md`](../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl indexer -am test` builds the indexers with their upstream modules. Each indexer passes the contract suites of its ports from [`core-testkit`](../core-testkit/).

## Read next

- [`modules.md`](../docs/architecture/modules.md): the module graph and the decisions behind the graph.
- [`ports.md`](../docs/architecture/ports.md): the Source ports and their contract suites.
- [`recording.md`](../docs/architecture/domains/recording.md): how a statement of a Source becomes a Fact.
- Facts by example for [`gix`](./git/gix/docs/facts-by-example.md), [`github`](./github/docs/facts-by-example.md) and [`gitlab`](./gitlab/docs/facts-by-example.md): one worked example for each indexer, from the answer of the Provider to the Facts.
- [`accounts.md`](../docs/architecture/domains/accounts.md): how an indexer states the people of a Source.
- [`indexing.md`](../docs/architecture/domains/indexing.md): the Index window that cuts what an indexer reads.
