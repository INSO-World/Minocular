# infrastructure/arangodb

`infrastructure/arangodb` reads the old ArangoDB store through the read ports. The module is deprecated and read-only.

## Responsible for

- The read ports only. The review meeting of 2026-11-24 settled the decision ([`roadmap.md`](../../docs/project/roadmap.md), section "Settled by the review meeting of 2026-11-24").
- Pure reading and mapping, with no domain logic ([ADR 0002](../../docs/adr/0002-append-only-facts-with-core-projections.md)).
- Undecided: which ArangoDB data the module reads ([`roadmap.md`](../../docs/project/roadmap.md), deferred decision "Data of the read-only ArangoDB store").

## Not responsible for

- Appending Facts. No Indexing Run appends Facts to ArangoDB ([`modules.md`](../../docs/architecture/modules.md), decision "ArangoDB is deprecated and read-only").
- Domain logic.

## How it fits in

- `infrastructure/arangodb` depends only on `core`, and the Maven Enforcer rule `enforce-layer-rules` in `infrastructure/pom.xml` enforces the limit.
- The module talks to ArangoDB through the Java driver. The module does not use Spring Data ArangoDB.
- The module stores an entity as a document and a Link as an edge ([`CONTEXT.md`](./CONTEXT.md)).

## Where the code goes

Goes in `infrastructure/arangodb`:

- Reading data from the old ArangoDB store.
- A configuration property that only `infrastructure/arangodb` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `infrastructure/arangodb`:

- Any write to ArangoDB.
- A table or a migration belongs in `infrastructure/sql`.

[`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl infrastructure/arangodb test` runs the tests with Testcontainers (`arangodb:3.12`, `ARANGO_NO_AUTH=1`). The module passes the read-port part of the store contract suite that the SQL store passes.

## Read next

- [`modules.md`](../../docs/architecture/modules.md): the decision "ArangoDB is deprecated and read-only".
- [`roadmap.md`](../../docs/project/roadmap.md): the decision of the review meeting and the deferred decision about the data.
- [`ports.md`](../../docs/architecture/ports.md): the read ports.
- [`infrastructure`](../): the group of the stores.
