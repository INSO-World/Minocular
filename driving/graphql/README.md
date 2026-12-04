# driving/graphql

`driving/graphql` holds the read-only query contract and its engine over the read ports of `core`. The module has no transport.

## Responsible for

- The query contract: the GraphQL schema (SDL). The SDL is public. A change to the SDL is a versioned change that consumers see ([ADR 0003](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md)).
- The engine that answers a query over the read ports of `core`.
- Read-only access. The schema defines queries only, and no Mutation or Subscription type exists yet ([`CONTEXT.md`](./CONTEXT.md)).

## Not responsible for

- Transport. The modules [`mcp`](../mcp/) and [`web`](../web/) mount the contract.
- The authentication of Readers. The HTTP layer does that work ([`access.md`](../../docs/architecture/domains/access.md)).
- Provider words. Every entity noun in the schema comes unchanged from the glossary.

## How it fits in

- The engine calls the read ports of `core`.
- The engine uses the library graphql-java directly, without spring-graphql ([ADR 0010](../../docs/adr/0010-graphql-engine-and-cli-parser.md), decision 1).
- `driving/graphql` depends only on `core`, and the rule `enforce-layer-rules` in `driving/pom.xml` enforces the limit.
- `mcp` and `web` depend on `driving/graphql`. `mcp` and `web` compile against `driving/graphql` and not against `core`. Therefore the engine does not expose `core` types in its public signatures. The contract goes in as query text plus variables, and comes out as a result.
- Proposal ([ADR 0006](../../docs/adr/0006-pseudonymization-layer.md)): the Pseudonymization layer sits between the engine and the read ports.

## Where the code goes

Goes in `driving/graphql`:

- A new field of the designed query contract.
- A resolver or a mapping of the engine.
- A configuration property that only `driving/graphql` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `driving/graphql`:

- The HTTP route `/graphql` belongs in `web`.
- The MCP wiring of the contract belongs in `mcp`.
- A field of the frozen schema of the old backend belongs in `legacy`.

[`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl driving/graphql test` runs resolver and mapping tests against fixtures of `core`. The mounts are tested in their own modules.

## Read next

- [`ADR 0003`](../../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md): the single query contract and the thin mounts.
- [`ports.md`](../../docs/architecture/ports.md): the read ports and the decision "Read ports batch by id".
- [`access.md`](../../docs/architecture/domains/access.md): who may read the query surface.
- [`pseudonymization.md`](../../docs/architecture/domains/pseudonymization.md): the proposed Pseudonymization layer.
- [`CONTEXT.md`](./CONTEXT.md): the query-contract vocabulary.
