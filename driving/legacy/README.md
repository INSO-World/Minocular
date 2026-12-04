# driving/legacy

`driving/legacy` serves the frozen GraphQL schema of the old backend at `/graphQl`. With `driving/legacy`, `binocular-frontend-new` runs on the new backend without a change to its production code ([`vision.md`](../../docs/project/vision.md), goal G3).

## Responsible for

- The Legacy mount: the frozen schema at `/graphQl`.
- Proposal (goal G9): from v1.1, the one implementation of the Legacy export. The Legacy mount serves the Legacy export at `GET /api/db-export`. The export command of `app` calls the one implementation to write the Legacy export to a file.
- The parity of the answers: the parity tests of the 23 queries of `binocular-frontend-new` prove the module ([`roadmap.md`](../../docs/project/roadmap.md), step R1). Decision (Product Owner, 2026-12-02): the parity tests run in `app` behind the Maven profile `parity`, against the old backend in a Testcontainer ([`engineering-practices.md`](../../docs/project/engineering-practices.md), section "Testing").
- Every Legacy presentation quirk that a 23-query reads. The module reproduces each quirk, bug for bug, from the raw values of the read ports ([`vision.md`](../../docs/project/vision.md), constraint C4). `core` returns raw numbers ([`ports.md`](../../docs/architecture/ports.md), `VcsProjectionReader`); this module builds every Legacy presentation value.
- The accepted differences, as rules the harness reads. No accepted difference lives here as code. Each is a row of the section "Deviations from the Legacy backend" of a domain-area doc, and the harness reads those rules from `driving/legacy/src/test/resources`.

## Not responsible for

- The designed query contract. The frozen schema is not the designed query contract of [ADR 0003](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md), and the frozen schema never shapes the data model (constraint C12).
- New features. A frozen interface gains no field and loses no field (constraint C3).
- Authentication. The Legacy mount serves without authentication (constraint C5).

## How it fits in

- `driving/legacy` reads `core` only through the read ports (constraint C8). The read ports are the only way in ([`ports.md`](../../docs/architecture/ports.md)).
- `driving/legacy` depends on `core` at compile scope. `driving/legacy` never depends on `graphql` or on another driving module.
- A Spring `@RestController` serves the frozen schema, and the library graphql-java runs the queries ([ADR 0010](../../docs/adr/0010-graphql-engine-and-cli-parser.md), decision 1).
- The rule `enforce-layer-rules` in `driving/pom.xml` stops any dependency on an indexer module or an infrastructure module.
- `app` hosts the Legacy mount and runs the export command.

## Where the code goes

Goes in `driving/legacy`:

- A field that `binocular-frontend-new` already reads from the old backend.
- The Legacy export.
- A configuration property that only `driving/legacy` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `driving/legacy`:

- A new feature for any consumer belongs in `driving/graphql`, as part of the designed query contract.

[`CONTEXT.md`](./CONTEXT.md) maps the names of the frozen schema to the glossary. Undecided: the mapping table. The contributors fill the table in step R1 of the roadmap. [`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl driving/legacy test` runs the tests. The parity tests of the 23 queries of `binocular-frontend-new` prove the module.

## Read next

- [`compatibility.md`](../../docs/architecture/domains/compatibility.md): what the Legacy mount and the Legacy export must keep serving.
- [`vision.md`](../../docs/project/vision.md): goals G3 and G9, and constraints C3, C5 and C11.
- [`ports.md`](../../docs/architecture/ports.md): the read ports.
- [`modules.md`](../../docs/architecture/modules.md): the decision "One query surface".
- [`roadmap.md`](../../docs/project/roadmap.md): step R1 and the parity tests.
