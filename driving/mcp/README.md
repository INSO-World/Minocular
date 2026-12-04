# driving/mcp

`driving/mcp` serves the read-only query contract to agent hosts over MCP (Streamable HTTP). The module turns MCP calls into calls of the `graphql` engine and back.

## Responsible for

- The MCP mount of the query contract. The surface is one tool that executes the contract, and the schema as a resource ([ADR 0003](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md)).
- The MCP library. Spring AI 2.0.2 is the chosen library ([`roadmap.md`](../../docs/project/roadmap.md), milestone M1b).

## Not responsible for

- The schema and the engine belong to [`driving/graphql`](../graphql/).
- A second query surface. A hand-written tool for each entity is a rejected option ([ADR 0003](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md)).
- Security inside a tool. Security is a task of the HTTP layer.

## How it fits in

- `driving/mcp` depends on `graphql` at compile scope and on nothing else. `core` is a runtime dependency only, so `mcp` cannot import a `core` type.
- `driving/mcp` never depends on `web`.
- Every request carries the access token of a Reader. The HTTP layer authenticates the request before the in-process engine call ([ADR 0004](../../docs/adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md), status `proposed`). The JWT filter must cover the MCP path. Without the filter, the engine is an open door.

## Where the code goes

Goes in `driving/mcp`:

- The MCP wiring of the contract.
- The mapping of MCP calls to engine calls.
- A configuration property that only `driving/mcp` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `driving/mcp`:

- A new field of the contract belongs in `driving/graphql`.
- The HTTP route `/graphql` belongs in `driving/web`.

[`CONTEXT.md`](./CONTEXT.md) maps the MCP protocol terms and holds the tool and resource names.

## Build and test

`mvn -pl driving/mcp test` runs the tests against the client test harness of the MCP SDK. The tests do not use a live agent host.

## Read next

- [`ADR 0003`](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md): the single query contract and the thin mounts.
- [`ADR 0004`](../../docs/adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md): the authentication of Readers.
- [`access.md`](../../docs/architecture/domains/access.md): who may read the query surface.
- [`driving/graphql`](../graphql/): the engine that `mcp` calls.
