---
status: accepted
---

# Hexagonal architecture with a single framework-free core and Maven-enforced module boundaries

Binocular is built as a hexagonal architecture (ports and adapters) with DDD, split into small Maven modules. One bounded context lives in a single framework-free `core` module. Everything that touches the outside world is an adapter module that depends only on `core`, so the direction of every dependency is enforced by the compiler, not by convention.

## Decision

- **`core`** holds the whole inside of the hexagon: the common domain model, the inbound and outbound ports, and the application layer (the use cases that orchestrate an indexing run). It is plain Kotlin. It has no Spring dependency, and Spring annotations never appear in it.
- **Driving adapters** (`web`, `cli`, and later an IDE-plugin entry) depend only on `core` and call its inbound ports. They are thin: parse input, call a port, render the result. They contain no logic of their own, so every driving adapter can do exactly what the others can.
- **Driven adapters** implement outbound ports of `core` and depend only on `core`. The one exception: indexers may additionally depend on a shared `indexer/http` module that holds HTTP, pagination and rate-limit mechanics. That code is transport-specific and would make `core` depend on a transport, so it stays out of `core`; `core` defines only the abstract outcomes of an outbound call (throttled until a time, unauthorized, unavailable). There are two kinds: `indexer-*` modules (extract from VCS, ITS and CI sources) and `infrastructure-*` modules (persist to a store). Each contains its own DTOs or persistence models and maps them to and from the domain types at its boundary. Those models never cross the module boundary.
- **`app`** is the composition root and the only module that depends on everything. It is the only place where Spring Boot wires the beans of `core` and the adapters together. It selects behaviour through commands.
- **`core-testkit`** holds the contract tests and shared fixtures for the ports. Every implementation of a port passes the same suite. Implementations of the same port are strictly interchangeable; there are no optional capability ports.
- **Enforcement:** Maven module dependencies are the primary mechanism. ArchUnit covers the layering of packages inside `core`. The module list is owned by `docs/architecture/modules.md` and is deliberately not repeated here (see the 2026-11-10 amendment).

## Considered options

- **One module, boundaries checked by Spring Modulith or ArchUnit only.** Rejected: a violation would be a failing test that can be skipped or forgotten, not a compile error.
- **One bounded context per source kind (VCS, ITS, CI), each with its own domain.** Rejected: links between the kinds (issue to commit, build to commit) are central to the product, so separate domains would need translation layers between our own contexts. Revisit if the language of one kind diverges.
- **A Kotlin Multiplatform `core`, so the same query logic can run in the browser through Wasm.** Deferred. `core` is JVM-only for now. Adopting this later means making `core` multiplatform-safe, which is a migration of `core` and not only a new thin adapter.

## Consequences

- `core` is the module most likely to grow. It is split only when a concrete trigger appears, for example a second consumer that needs just a part of it.
- A port without a contract suite in `core-testkit` is incomplete.
- Because `core` carries no framework annotations, `app` contains wiring code that a Spring-annotated design would not need.
- In this project "application layer" means the use cases inside `core`. The `web`, `cli` and IDE modules are driving adapters, not "applications".

## Amendment (2026-11-10, planning round)

- **The module list is designed in `docs/architecture/modules.md`.** The poms implement it, not the other way round, so decided modules and edges are drawn before a pom carries them. This replaces the sentence in the Enforcement bullet that made the poms the owner. CI still fails when a pom module is missing from the diagram.
- **One module per Provider.** A Provider's indexer covers all the Source kinds it serves (`github` and `gitlab` each do ITS and CI). Authentication, the HTTP client and the rate-limit budget are per Provider, and splitting by Source kind would spread that state across modules.
- **One composition root.** `app` is the only deployable. Commands select what runs (index, serve; ADR 0006 proposes two more: the export and the generation of a Pseudonymization key). `app` hosts the Reader authentication of ADR 0004 and loads the Project and Source configuration, which are its only non-wiring responsibilities. Proposal (ADR 0006): `app` also reads the Pseudonymization switches and the Pseudonymization key, and refuses to start `serve` or the export when a switch is on and no Pseudonymization key is configured.
- **Mounts reach `core` only through `graphql`** (ADR 0003). `cli` calls the run ports of `core` directly.
