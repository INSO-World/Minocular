# infrastructure

`infrastructure` groups the driven adapters that store data. The adapters store and map, and they hold no logic ([ADR 0002](../docs/adr/0002-append-only-facts-with-core-projections.md)). The folder holds no code of its own.

## Responsible for

- Holding two modules: [`sql`](./sql/) and [`arangodb`](./arangodb/).
- The rule `enforce-layer-rules` in `infrastructure/pom.xml`. The rule applies to every child module.
- Interchangeable stores. Both stores pass one shared contract suite from `core-testkit`.

## Not responsible for

- Logic. `core` computes the Current state and the Links. A store only keeps them ([ADR 0002](../docs/adr/0002-append-only-facts-with-core-projections.md)).
- Reading Providers. The modules in [`indexer`](../indexer/) do that work.
- Serving queries to consumers. The modules in [`driving`](../driving/) do that work.

## How it fits in

- `sql` implements the ports `FactLog` and `RunRegistry`, and the read ports. `arangodb` implements the read ports only ([`ports.md`](../docs/architecture/ports.md)).
- A child depends only on `core`. A child cannot depend on `web`, `cli`, an indexer module or `app`. The rule `enforce-layer-rules` enforces the ban.

```mermaid
flowchart LR
    core["core"]
    sql["infrastructure/sql"]
    arango["infrastructure/arangodb"]
    sql -->|FactLog, RunRegistry, read ports| core
    arango -->|read ports| core
```

## Where the code goes

- A table, a migration or an SQL statement goes in `sql`.
- Reading data from the old ArangoDB store goes in `arangodb`.
- A rule that decides which Fact is the current one goes in `core`, not in a store.
- A configuration property goes in the module that uses the property, with its config class and its metadata entry ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties").

[`where-does-my-change-go.md`](../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl infrastructure -am test` builds the stores with their upstream modules. Both stores pass one shared contract suite from [`core-testkit`](../core-testkit/). The shared suite proves that the stores are interchangeable.

## Read next

- [`ports.md`](../docs/architecture/ports.md): the rows `FactLog`, `RunRegistry` and the read ports, and what the store contract suites prove.
- [`domain-model.md`](../docs/architecture/domain-model.md): the section "Consistency boundaries".
- [`recording.md`](../docs/architecture/domains/recording.md): the Fact identity and the fields of a Fact that a store keeps.
- [`ADR 0002`](../docs/adr/0002-append-only-facts-with-core-projections.md): append-only Facts, and projections in `core`.
