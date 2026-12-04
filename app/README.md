# app

`app` is the only deployable module. `app` wires `core` and all adapters together, loads the Project and Source configuration, and selects what runs by command and profile.

## Responsible for

- The wiring. Spring Boot wires `core` and the adapters ([ADR 0001](../docs/adr/0001-hexagonal-architecture-single-core.md)).
- The commands. `index` starts an Indexing Run, and `serve` serves the query surface. A profile selects a concrete store and indexer wiring ([`CONTEXT.md`](./CONTEXT.md)).
- The configuration. `app` loads the Project and Source configuration as the port `ProjectCatalog` ([`project.md`](../docs/architecture/domains/project.md)). `app` binds the configuration properties that `core` needs and passes plain Kotlin values to the `UseCase` classes ([`core`](../core/README.md), rule 4).
- Proposal ([ADR 0004](../docs/adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md)): the Reader authentication ([`access.md`](../docs/architecture/domains/access.md)).
- Proposal ([ADR 0006](../docs/adr/0006-pseudonymization-layer.md)): the Pseudonymization switches and the Pseudonymization key ([`pseudonymization.md`](../docs/architecture/domains/pseudonymization.md)).
- Proposal ([ADR 0006](../docs/adr/0006-pseudonymization-layer.md)): the command that exports a portable database file, and the one-shot command that generates a Pseudonymization key.
- Proposal (goal G9 of [`vision.md`](../docs/project/vision.md)): from v1.1, the command that writes the Legacy export of one Project to a file. The command calls the Legacy export of [`driving/legacy`](../driving/legacy/README.md).
- The architecture tests. Only `app` sees every module, so the ArchUnit rules over every module live in the tests of `app`.

## Not responsible for

- Domain logic and business rules. `app` holds fewer rules than the modules that `app` composes.
- The names and the flags of the commands. They belong to the driving adapters ([`driving/cli`](../driving/cli/README.md)).

## How it fits in

- `app` is the one module that may depend on every module (`app/pom.xml`). Every module except `app` may depend only on the modules that [`modules.md`](../docs/architecture/modules.md) shows.
- The `app/pom.xml` is the only place that declares the dependencies of `app`. Do not add business rules or domain code to `app`.

```mermaid
flowchart TB
    app["app"]
    core["core"]
    cli["driving/cli"]
    web["driving/web"]
    mcp["driving/mcp"]
    legacy["driving/legacy"]
    gix["indexer/git/gix"]
    github["indexer/github"]
    gitlab["indexer/gitlab"]
    sql["infrastructure/sql"]
    arango["infrastructure/arangodb"]
    app -->|ProjectCatalog| core
    app --> cli
    app --> web
    app --> mcp
    app --> legacy
    app --> gix
    app --> github
    app --> gitlab
    app --> sql
    app --> arango
```

## Where the code goes

Goes in `app`:

- A configuration property that `core` or more than one module uses, with its config class and its metadata entry ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties").
- The wiring of the modules.

Does not go in `app`:

- A rule of the domain belongs in `core`.
- A command-line flag or an exit code belongs in `driving/cli`.
- A configuration property that only one adapter uses belongs in that adapter ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties").

[`where-does-my-change-go.md`](../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl app test` runs the tests. Most of them are wiring tests: each command and each profile assembles the right adapters. The tests of the behaviour live in `core` or in the adapters.

The tests of `app` also hold the ArchUnit rules over every module (`architecture/ArchitectureRules`). `ArchitectureTest` reads the `target/classes` of each module, so the test needs the whole reactor compiled: run `mvn test` from the root. `ArchitectureRulesTest` proves each rule against the fixtures in `architecture/fixture`.

## Read next

- [`modules.md`](../docs/architecture/modules.md): the decision "One composition root".
- [`project.md`](../docs/architecture/domains/project.md): the Project and Source configuration.
- [`access.md`](../docs/architecture/domains/access.md): the Reader authentication.
- [`pseudonymization.md`](../docs/architecture/domains/pseudonymization.md): the Pseudonymization switches and key.
- [`implementation/README.md`](../docs/architecture/implementation/README.md): the section "Configuration properties" and the row "Configuration properties and profiles".
