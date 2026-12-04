# indexer/http

`indexer/http` holds the HTTP mechanics that the Provider indexers share: client setup, pagination, rate limits and retries. The module has no domain logic.

## Responsible for

- The transport mechanics that more than one Provider indexer needs.
- The outcomes of a call that `core` defines: throttled until a time, unauthorized and unavailable. `indexer/http` returns the outcomes as values ([`ports.md`](../../docs/architecture/ports.md), decision "Call outcomes are values, not a port").

## Not responsible for

- Domain logic. `indexer/http` does not interpret an outcome as domain state.
- Authentication. Each Provider module owns its authentication ([`modules.md`](../../docs/architecture/modules.md), decision "One module per Provider").
- Git. The git indexer does not use `indexer/http`, because git is not HTTP.

## How it fits in

- A Provider indexer never depends on the indexer of another Provider. [`github`](../github/) and [`gitlab`](../gitlab/) share transport code only through `indexer/http` ([`modules.md`](../../docs/architecture/modules.md)).
- `indexer/http` depends only on `core`.
- The Maven Enforcer rule `enforce-layer-rules` in `indexer/pom.xml` enforces the dependencies.

```mermaid
flowchart LR
    github["indexer/github"]
    gitlab["indexer/gitlab"]
    http["indexer/http"]
    core["core"]
    github --> http
    gitlab --> http
    http -->|call outcomes| core
```

## Where the code goes

Goes in `indexer/http`:

- Pagination, rate-limit and retry code for HTTP APIs.
- Client setup that two Providers share.
- A configuration property that only `indexer/http` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `indexer/http`:

- A GitHub field name or a GitLab field name belongs in the module of that Provider.
- The login with an access token belongs in the module of that Provider.

[`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples. [`CONTEXT.md`](./CONTEXT.md) maps the transport vocabulary to the outcomes of `core`.

## Build and test

`mvn -pl indexer/http test` runs the tests. The tests check the pagination and the rate-limit mechanics against a fake server. They do not use a live Provider.

## Read next

- [`ports.md`](../../docs/architecture/ports.md): the decision "Call outcomes are values, not a port".
- [`modules.md`](../../docs/architecture/modules.md): the decision "One module per Provider".
- [`ADR 0001`](../../docs/adr/0001-hexagonal-architecture-single-core.md): why the HTTP mechanics stay out of `core`.
- [`indexer`](../): the group of the indexers.
