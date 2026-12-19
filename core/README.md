# core

`core` holds the domain model, the ports and the use cases of Binocular. `core` is plain Kotlin and uses no framework ([ADR 0001](../docs/adr/0001-hexagonal-architecture-single-core.md)).

## Responsible for

- The domain model: the entities, the values and the rules of the twelve domain areas ([`domains/README.md`](../docs/architecture/domains/README.md)).
- One class for each kind of entity, such as `Commit` in `vcs/domain`, with its key as the nested type `Commit.Key`. Each class extends `Entity`, which computes the iid from the Project and the key ([ADR 0008](../docs/adr/0008-entity-classes-and-the-iid.md)). The column "Class in `core`" of [`domain-model.md`](../docs/architecture/domain-model.md) names the class of each kind of entity.
- The inbound ports that start the use cases ([`use-cases.md`](../docs/architecture/use-cases.md)) and the outbound ports that reach the outside world ([`ports.md`](../docs/architecture/ports.md)).
- The use cases: one class for each inbound port, for example `StartIndexingRunUseCase`.
- The values that `core` derives from the Facts: the Current state, the Links and the Ownership ([ADR 0002](../docs/adr/0002-append-only-facts-with-core-projections.md)).
- The error model: sealed results for expected outcomes, and exceptions for failures ([ADR 0007](../docs/adr/0007-error-model.md)).

## Not responsible for

- Reading a Provider, storing data or serving a query. Each task belongs to an adapter module ([ADR 0001](../docs/adr/0001-hexagonal-architecture-single-core.md)).
- The words of a Provider. `core` uses the terms of the glossary, and the glossary lists the Provider terms under `_Avoid_` ([`CONTEXT.md`](../CONTEXT.md)).
- Computing inside a store. Stores map and store, and they do not compute ([ADR 0002](../docs/adr/0002-append-only-facts-with-core-projections.md)).
- Configuration and logging. `app` binds the configuration, and the driving adapters and `app` log (rules 4 and 7 below).

## How it fits in

- Driving adapters call the inbound ports. `app` constructs the `UseCase` classes (rule 3 below).
- `core` calls the outbound ports. The indexers and the stores implement them ([`ports.md`](../docs/architecture/ports.md)).
- At compile scope, `core` depends only on Kotlin and on the JetBrains `annotations`. The Maven Enforcer rule `enforce-core-purity` in `core/pom.xml` also allows the library `kotlinx-coroutines-core` ([ADR 0009](../docs/adr/0009-tech-stack.md), decision 5). `core/pom.xml` declares `kotlinx-coroutines-core`, because `StartIndexingRunUseCase` runs each Indexing Run in a coroutine. The rule bans every further compile dependency. A new compile dependency is a deliberate change. The pull request that adds the dependency must also update the rule and the ADR.
- Append-only Facts and the projections in `core` are the contract ([ADR 0002](../docs/adr/0002-append-only-facts-with-core-projections.md)).

```mermaid
flowchart TB
    subgraph area["one domain area, for example indexing"]
        usecase["application/usecase: StartIndexingRunUseCase"]
        inbound["application/port/inbound: StartIndexingRun"]
        outbound["application/port/outbound:<br/>outbound ports,<br/>for example RunRegistry,<br/>FactLog, VcsSource,<br/>ItsSource and CiSource"]
        domain["domain: entities, values,<br/>results and rules,<br/>for example RunSummary,<br/>SourceSummary, and<br/>KindSources, startOrder<br/>and countItems in Reading.kt"]
    end
    subgraph other["another domain area, for example project"]
        catalog["application/port/outbound: ProjectCatalog"]
        projectDomain["domain: Project and Source"]
    end
    usecase -->|implements| inbound
    usecase -->|calls| outbound
    usecase -->|calls| catalog
    usecase --> domain
    inbound --> domain
    outbound --> domain
    domain --> projectDomain
    catalog --> projectDomain
```

## Where the code goes

Goes in `core`:

- A rule for the way a statement of a Source becomes a Fact.
- A rule that links a Commit to an Issue.
- A rule that rejects a run with another Index window.

Does not go in `core`:

- The syntax of a Mention such as `#12` belongs in `indexer/github` and `indexer/gitlab`.
- A table or a migration belongs in `infrastructure/sql`.
- A log line belongs in a driving adapter or in `app`.
- A configuration property belongs in `app` ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties").

[`where-does-my-change-go.md`](../docs/architecture/where-does-my-change-go.md) lists more examples.

### Rules inside `core`

Decision (Product Owner, 2026-11-23; kickoff item D10 of [`kickoff.md`](../docs/project/kickoff.md)). The package names are in [`implementation/README.md`](../docs/architecture/implementation/README.md), section "Package names".

```
at.ac.inso.busy.binocular.core.<domain area>/
  domain/              entity types, value types, result types and the rules of the domain area
  application/
    port/inbound/      one interface for each inbound port of use-cases.md
    port/outbound/     the outbound ports of ports.md that the domain area defines
    usecase/           one class for each inbound port, which implements the interface
```

`<domain area>` is one row of the catalog in [`domains/README.md`](../docs/architecture/domains/README.md). `core` has no `adapter/` package, because each adapter is a Maven module of its own.

1. A class in `domain/` depends on no class in `application/`.
2. `application/port/` holds only interfaces; a type in the signature of a port lives in `domain/`.
3. Each inbound port is an interface in `application/port/inbound/`. The interface carries the name of the inbound port, for example `StartIndexingRun`. The interface has exactly one public method. The implementation lives in `application/usecase/`. The class carries the name of the interface with the suffix `UseCase`, for example `StartIndexingRunUseCase`. A driving adapter depends only on the interface. `app` constructs the `UseCase` class.
4. `core` reads no configuration property. `app` binds the properties and passes a plain Kotlin value to the constructor of the `UseCase` class. [`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties", owns the rule.
5. Code in `core` reads the current time only from a `java.time.Clock` that the constructor receives. Code in `core` never calls `Instant.now()` without a `Clock`. Decision (Product Owner, 2026-12-07, issue #7): a test passes a `Clock` that only the test moves. Example: `Clock.fixed`, or the class `MutableClock` in `IndexingFakes.kt`.
6. Every point in time in `core` is a `java.time.Instant` truncated to milliseconds, for example `2026-11-02T07:00:00.000Z`. `core` truncates each `Instant` that a Provider or the `Clock` supplies. Then two stores that keep different precisions return one Fact identity for one statement ([`recording.md`](../docs/architecture/domains/recording.md), section "Fact identity"). A Provider can state a UTC offset next to a point in time. Git does this for the author date and the committer date. `core` keeps each offset that a Provider states as a Fact of its own ([`vcs.md`](../docs/architecture/domains/vcs.md), point 7).
7. `core` does not log. `core` reports progress, warnings and failures only through the run snapshot and the Run summary ([`indexing-run.md`](../docs/architecture/indexing-run.md)). The driving adapters and `app` log.
8. A domain area may depend on another domain area. No two domain areas depend on each other in a cycle. The domain area `project` depends on no other domain area. The domain area `recording` depends on no domain area except `project`. The Fact identity contains the Source, so `recording` depends on `project` ([`recording.md`](../docs/architecture/domains/recording.md), section "Fact identity"). Each domain area except `project` and `recording` may use the Source and the Project. Each domain area except `project` and `recording` may also use the Fact and the key of an entity. The domain area `indexing` orchestrates the rebuild of the projections and may depend on every domain area ([`2026-11-23-concept-review.md`](../docs/review/2026-11-23-concept-review.md), decision 6b).
9. No port of `core` declares a `suspend` function ([ADR 0009](../docs/adr/0009-tech-stack.md), decision 5). `core` runs asynchronous work in coroutines of `kotlinx-coroutines-core`. The coroutines run on a dispatcher that `core` makes from a `java.util.concurrent.Executor`. The constructor of the `UseCase` class receives the `Executor`. A test on one thread runs inside `runTest` of the library `kotlinx-coroutines-test`. The test passes a `StandardTestDispatcher` that shares the `TestCoroutineScheduler` of `runTest` as the `Executor`, through `asExecutor()`. Examples: `StandardTestDispatcher(testScheduler)` inside `runTest`, or a `StandardTestDispatcher()` that the test also passes to `runTest(dispatcher)`, as `StartIndexingRunUseCaseFixture` does. `asCoroutineDispatcher()` returns the `StandardTestDispatcher` again, so each `delay` takes virtual time and no real time. The test calls `advanceUntilIdle()` before the test reads the run snapshot, because `StartIndexingRun` returns after the begin. Decision (Product Owner, 2026-12-07, issue #7): a test on several threads passes an `Executor` of real threads instead. Example: the class `TestThreads` in the test file `StartIndexingRunUseCaseFixture.kt`. A test on several threads waits until the `Executor` has no task left, and then reads the run snapshot. `enforce-core-purity` bans only compile-scope dependencies, so `core` may use `kotlinx-coroutines-test` in test scope.

The ArchUnit test `ArchitectureTest` in `app` checks the rules 1, 2, 3, 5, 7 and 8. The test also checks the types of rule 6: no class of `core` uses `java.util.Date`, `LocalDateTime`, `ZonedDateTime`, `OffsetDateTime` or `kotlin.time.Instant`. The reviewer checks rule 4, rule 9 and the truncation to milliseconds of rule 6.

## Build and test

`mvn -pl core test` runs the unit tests. The abstract contract suites for the ports live in [`core-testkit`](../core-testkit/) and run against every adapter.

## Read next

- [`domains/README.md`](../docs/architecture/domains/README.md): the domain areas and the decision tree that assigns a change to one of them.
- [`domain-model.md`](../docs/architecture/domain-model.md): the key of an entity, the class of each kind of entity, the invariants and the consistency boundaries.
- [`ports.md`](../docs/architecture/ports.md): every outbound port and what its contract suite proves.
- [`use-cases.md`](../docs/architecture/use-cases.md): every inbound port.
- [`indexing-run.md`](../docs/architecture/indexing-run.md): the flow of one Indexing Run through `core`.
