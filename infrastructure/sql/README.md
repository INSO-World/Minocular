# infrastructure/sql

`infrastructure/sql` stores Facts in SQLite. PostgreSQL follows only when SQLite shows a problem (decision of the review meeting of 2026-11-24, [`roadmap.md`](../../docs/project/roadmap.md)).

## Responsible for

- The ports `FactLog` and `RunRegistry`, and the read ports ([`ports.md`](../../docs/architecture/ports.md)).
- The SQL dialect strategy (section "Dialect strategy" below).
- The portable database file (section "Portable database" below).
- Pure storing and mapping, with no domain logic ([ADR 0002](../../docs/adr/0002-append-only-facts-with-core-projections.md)).

## Not responsible for

- Logic. `core` decides which Fact is the current one. The store only keeps the result.
- An ORM. The module uses no ORM, so it uses neither JPA nor the DAO API of Exposed. Exposed does not create the schema. Flyway migrations create the schema.
- Spring Data JDBC. The module does not use Spring Data JDBC, because Spring Data JDBC has no dialect for SQLite or DuckDB.
- The old ArangoDB store. The module [`arangodb`](../arangodb/) reads the old store.

## How it fits in

- `infrastructure/sql` depends only on `core`, and the Maven Enforcer rule `enforce-layer-rules` in `infrastructure/pom.xml` enforces the limit.
- The module uses the Kotlin library Exposed and Flyway migrations. Each SQL dialect has its own folder of `.sql` files ([`implementation/README.md`](../../docs/architecture/implementation/README.md)).
- Decision (Product Owner, 2026-12-02): the module uses the Exposed modules `exposed-core` and `exposed-jdbc`. The module does not use `exposed-dao`.
- Decision (Product Owner, 2026-12-02): the module runs each transaction with the function `transaction` of Exposed. The module does not use the annotation `@Transactional` or the transaction manager of Spring.
- The module passes the store contract suite from `core-testkit`.

## Where the code goes

Goes in `infrastructure/sql`:

- A table, a migration or an SQL statement, in the folder of its SQL dialect.
- A configuration property that only `infrastructure/sql` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `infrastructure/sql`:

- A rule that decides which Fact is the current one belongs in `core`, domain area `recording`.

The file [`CONTEXT.md`](./CONTEXT.md) of `infrastructure/sql` adds no domain terms. [`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples.

### Dialect strategy

The module abstracts over SQL dialects. SQLite is the first target. PostgreSQL is the possible second target, when SQLite shows a problem. Portable SQL that works on both is preferred, and the reference database in the contract tests enforces the preference.

### Appending Facts

The store appends Facts in chunks of at most 1,000 rows per `batchInsert` call. Each call sets `shouldReturnGeneratedValues = false`. In a probe, one call with 1,000,000 rows ran out of memory at a heap of 1 GB. The row "The SQL store" of [`implementation/README.md`](../../docs/architecture/implementation/README.md) records the probe.

### Portable database

Deferred ([`roadmap.md`](../../docs/project/roadmap.md), deferred decision "Portable database file"). Until then, the Legacy export feeds the demo page.

When Binocular publishes a portable database file, the file is a public contract, separate from the application version ([ADR 0002](../../docs/adr/0002-append-only-facts-with-core-projections.md), Consequences).

Decision (review meeting, 2026-11-24): the demo page reads its data with DuckDB. Undecided: whether the portable database stays a SQLite file that DuckDB reads, or becomes a DuckDB file ([`roadmap.md`](../../docs/project/roadmap.md), deferred decision "Portable database file").

Undecided: whether a published SQLite file must also be readable by sqlite-wasm (`journal_mode=DELETE`, not WAL). The rule comes from the time before the DuckDB decision. The deferred decision "Portable database file" settles the question.

Every column of the SQLite schema has a declared type. The `sqlite` extension of DuckDB reads a column without a declared type as `BLOB`. The extension also reads a column as `BLOB` when the declared type contains `BLOB`.

Proposal: an optional module writes a DuckDB file from the SQLite store.

### Schema version

The portable schema carries its own version number. The version number is independent of the SemVer of the application ([`engineering-practices.md`](../../docs/project/engineering-practices.md), section "Versioning and releases").

## Build and test

`mvn -pl infrastructure/sql test` runs the tests. The tests of SQLite use an embedded SQLite. The tests of PostgreSQL use Testcontainers. No test checks a portable database file, because the portable database file is deferred (section "Portable database").

## Read next

- [`implementation/README.md`](../../docs/architecture/implementation/README.md): the row "The SQL store: Exposed, Flyway, one folder of migrations per dialect".
- [`ports.md`](../../docs/architecture/ports.md): the store ports and their contract suites.
- [`recording.md`](../../docs/architecture/domains/recording.md): the Fact identity and the fields of a Fact.
- [`roadmap.md`](../../docs/project/roadmap.md): the deferred decision "Portable database file".
- [`infrastructure`](../): the group of the stores.
