# driving/web

`driving/web` serves the query contract over HTTP at `/graphql`, for the frontend and the IntelliJ plugin. The module owns no schema and no business rule.

## Responsible for

- The HTTP mount of the query contract ([ADR 0003](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md)).
- The request tests: the mount serves the contract and rejects unauthenticated requests.

## Not responsible for

- The schema and the engine belong to [`driving/graphql`](../graphql/).
- Resolver behaviour. The tests of `graphql` cover resolver behaviour.
- Authentication logic inside the engine. Authentication is a task of the HTTP layer ([ADR 0004](../../docs/adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md), status `proposed`).

## How it fits in

- `driving/web` reaches `core` only through `graphql`. `core` is a runtime dependency, so a direct import of a `core` type is a compile error.
- `driving/web` never depends on `mcp` or on another driving sibling.
- The rule `enforce-layer-rules` in `driving/pom.xml` stops any dependency on an indexer module or an infrastructure module.

## Where the code goes

Goes in `driving/web`:

- The HTTP route `/graphql`.
- The check of the access token of a Reader before a request reaches the engine.
- A configuration property that only `driving/web` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `driving/web`:

- A new field of the contract belongs in `driving/graphql`.
- The MCP wiring belongs in `driving/mcp`.

[`CONTEXT.md`](./CONTEXT.md) lists the transport terms. The schema names belong to [`graphql`](../graphql/CONTEXT.md).

## Build and test

`mvn -pl driving/web test` runs thin request tests. The tests show that the mount serves the contract and rejects unauthenticated requests.

## Read next

- [`ADR 0003`](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md): the single query contract and the thin mounts.
- [`ADR 0004`](../../docs/adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md): the authentication of Readers.
- [`access.md`](../../docs/architecture/domains/access.md): who may read the query surface.
- [`driving/graphql`](../graphql/): the engine that `web` calls.
