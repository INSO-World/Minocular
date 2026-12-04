# Modules

Granularity: Maven modules and the direction of their dependencies. This page is the decided module structure; the poms implement it, and CI fails if a module in the poms is missing here. The rules behind the arrows are in [ADR 0001](../adr/0001-hexagonal-architecture-single-core.md) and [ADR 0003](../adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md). The goals `core`'s inbound ports serve are one page: [use-cases.md](./use-cases.md); the outbound ports and their implementers are [ports.md](./ports.md). The rest of the technical shape, such as the tech stack, the package names and the configuration properties, is in [`implementation/README.md`](./implementation/README.md).

## Structural decisions

Five structural decisions are visible in the diagrams, because each is expensive to change later:

- **One query surface.** `web` and `mcp` reach `core` only through `graphql`. They are transport mounts and never call the read ports themselves, so there cannot be a second designed query contract. Proposal ([`vision.md`](../project/vision.md), constraint C3 and change U4): `legacy` is the one exception. `legacy` serves the frozen GraphQL schema of the old backend at `/graphQl` and reads the read ports of `core` directly, because the frozen schema is not the designed query contract and must not shape the data model (constraint C12).
- **One module per Provider.** `github` and `gitlab` each serve both ITS and CI, because authentication, the HTTP client and the rate-limit budget are per Provider. Siblings never depend on each other; `github` and `gitlab` share mechanics through `http`.
- **One git indexer.** Decision (review meeting, 2026-11-24; [`roadmap.md`](../project/roadmap.md), section "Settled by the review meeting of 2026-11-24"): `indexer/git/gix` is the only git indexer and implements both `VcsSource` and `DiffEngine`; the module `indexer/git/jgit` is removed.
- **ArangoDB is deprecated and read-only.** Decision (review meeting, 2026-11-24; [`roadmap.md`](../project/roadmap.md), section "Settled by the review meeting of 2026-11-24"): `infrastructure/arangodb` implements only the read ports, and no Indexing Run appends Facts to ArangoDB.
- **One composition root.** `app` is the only deployable and the only module that depends on every adapter ([ADR 0001](../adr/0001-hexagonal-architecture-single-core.md), amendment of 2026-11-10). Commands select what runs. [`app/README.md`](../../app/README.md) owns the tasks of `app`, and the diagram "Layers and calls" of [`implementation/README.md`](./implementation/README.md) shows them.

## Adapters and core

An arrow is a compile dependency. Every arrow points towards `core`, so `core` is at the bottom of the diagram.

```mermaid
flowchart TB
    subgraph driving["driving: driving adapters"]
        direction LR
        web["web: HTTP mount of the contract"]
        mcp["mcp: MCP mount of the contract"]
        cli["cli: start, cancel and follow runs"]
        legacy["legacy: Legacy mount and Legacy export"]
        graphql["graphql: query contract and engine"]
    end

    subgraph indexer["indexer: driven adapters for Sources"]
        direction LR
        github["github: ITS and CI"]
        gitlab["gitlab: ITS and CI"]
        gix["git/gix: VCS and diff hunks"]
        http["http: HTTP, pagination, rate limits"]
    end

    subgraph infrastructure["infrastructure: driven adapters for stores"]
        direction LR
        sql["sql: SQL store"]
        arango["arangodb: deprecated, read-only"]
    end

    core["core: domain, ports, application layer"]

    web --> graphql
    mcp --> graphql
    graphql --> core
    cli --> core
    legacy --> core

    github --> http
    gitlab --> http
    github --> core
    gitlab --> core
    http --> core
    gix --> core

    sql --> core
    arango --> core
```

The table names the role of each module towards `core`: the ports that the module calls or implements. A module that implements a port passes the contract suite of the port in `core-testkit`.

| Module | Role towards `core` |
|---|---|
| `cli` | Calls the run ports and reads the run snapshot. |
| `graphql` | Calls the read ports. |
| `legacy` | Calls the read ports. |
| `http` | Returns the call outcomes that `core` defines. |
| `git/gix` | Implements `VcsSource` and `DiffEngine`. |
| `github` | Implements `ItsSource`, `CiSource` and `MentionFinder`. |
| `gitlab` | Implements `ItsSource`, `CiSource` and `MentionFinder`. |
| `sql` | Implements `FactLog`, `RunRegistry` and the read ports. |
| `arangodb` | Implements the read ports. |
| `app` | Implements `ProjectCatalog`. |

## app and the tests

A solid arrow is a compile dependency. A dashed arrow is a test-scope dependency. `app` depends on each module that `app` wires, and on `core` for the port `ProjectCatalog`. `core-testkit` holds the contract tests and the fixtures of the ports.

```mermaid
flowchart LR
    app["app: composition root"]

    subgraph wired["modules that app wires"]
        direction TB
        web["web"]
        cli["cli"]
        mcp["mcp"]
        legacy["legacy"]
        gix["git/gix"]
        github["github"]
        gitlab["gitlab"]
        sql["sql"]
        arango["arangodb"]
    end

    http["http"]
    testkit["core-testkit: contract tests and fixtures"]
    core["core"]

    app --> web & cli & mcp & legacy
    app --> gix & github & gitlab
    app --> sql & arango
    app --> core

    gix & github & gitlab & sql & arango -.-> testkit
    http -.-> testkit
    testkit --> core
```

## Proposed modules without a pom

Proposal: the modules below follow from goals of [`vision.md`](../project/vision.md) that the Product Owner has not accepted. None of the modules below has a pom yet, and the diagrams above do not show them. The contributors add each module to the diagram and to the poms in the change that creates the module.

| Module or part | Goal | Place and dependencies |
|---|---|---|
| `indexer/jira` | G18: Jira as a second ITS Provider of one Project | A sibling of `github` and `gitlab` in `indexer/`. `indexer/jira` implements `ItsSource` and `MentionFinder` ([ports.md](./ports.md)) and depends on `core` and on `http`. |
| `indexer/sonar` | G16: Sonar analyses as the Source kind QA | A sibling of `github` and `gitlab` in `indexer/`. `indexer/sonar` implements the proposed port `QaSource` ([ports.md](./ports.md)) and depends on `core` and on `http`. Undecided: the Providers SonarQube Server and SonarQube Cloud, as in goal G16. |
| The GitLab archive adapter | G15: GitLab archives, release v1.2 | Inside `indexer/gitlab`, not a module of its own; [`indexer/gitlab/README.md`](../../indexer/gitlab/README.md) gives the reasons. |
| The test results of a Pipeline Run | G17: test results per Pipeline Run | No new module: `github` and `gitlab` deliver the test results through `CiSource` ([ports.md](./ports.md)). |
