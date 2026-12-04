# core-testkit

`core-testkit` holds the contract tests and the shared fixtures for the ports of `core`.

## Responsible for

- One abstract contract suite for each port. The column "The suite proves" in [`ports.md`](../docs/architecture/ports.md) states the content of each suite.
- The shared fixtures that the suites use.
- Making the adapters interchangeable. Every implementation of a port passes the contract suite of the port, and a port without a suite is incomplete ([ADR 0001](../docs/adr/0001-hexagonal-architecture-single-core.md)).

## Not responsible for

- Production code. Nothing in production depends on `core-testkit`.
- A test for a behaviour that only one Provider or one store has. That test lives in the module of the adapter ([`engineering-practices.md`](../docs/project/engineering-practices.md), section "Testing").
- New domain terms. The suites reuse the port terms of the glossary.

## How it fits in

- Adapters depend on `core-testkit` in test scope.
- `core-testkit` depends only on `core` and on JUnit.
- The main sources are test classes. Therefore `jacoco.skip` is set, and JUnit is a compile-scope dependency in `core-testkit`.

```mermaid
flowchart LR
    testkit["core-testkit"]
    core["core"]
    gix["indexer/git/gix"]
    github["indexer/github"]
    gitlab["indexer/gitlab"]
    sql["infrastructure/sql"]
    arango["infrastructure/arangodb"]
    testkit --> core
    gix -.->|test scope| testkit
    github -.->|test scope| testkit
    gitlab -.->|test scope| testkit
    sql -.->|test scope| testkit
    arango -.->|test scope| testkit
```

## Where the code goes

The package names start with `at.ac.inso.busy.binocular.testkit`. A package name cannot contain a hyphen ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Package names").

Goes in `core-testkit`:

- A contract test that every implementation of one port must pass.
- A fixture that two or more suites share.

Does not go in `core-testkit`:

- A test for a behaviour that only one adapter has belongs in the module of that adapter.
- A unit test of `core` belongs in `core`.
- A configuration property belongs in the module that uses the property ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties").

## Build and test

`mvn -pl core-testkit test` runs the tests. The suites are abstract. Each adapter runs a suite by subclassing the suite. The message "no tests to run" in `core-testkit` is correct until the adapters exist.

## Read next

- [`ports.md`](../docs/architecture/ports.md): the section "The ports and their contract suites".
- [`domain-model.md`](../docs/architecture/domain-model.md): the index of the invariants.
- [`engineering-practices.md`](../docs/project/engineering-practices.md): the section "Testing".
- [`ADR 0001`](../docs/adr/0001-hexagonal-architecture-single-core.md): why every port has a contract suite.
- [`CONTEXT.md`](./CONTEXT.md): the suite-level conventions.
