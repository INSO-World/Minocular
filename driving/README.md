# driving

`driving` groups the driving adapters. The adapters call the inbound ports of `core` and hold no logic of their own ([ADR 0001](../docs/adr/0001-hexagonal-architecture-single-core.md)). The folder holds no code of its own.

## Responsible for

- Holding five modules: [`cli`](./cli/), [`graphql`](./graphql/), [`legacy`](./legacy/), [`mcp`](./mcp/) and [`web`](./web/).
- The rule `enforce-layer-rules` in `driving/pom.xml`. The rule applies to every child module.

## Not responsible for

- Logic of the domain. The logic belongs to [`core`](../core/).
- Reading Providers or storing data. The modules in [`indexer`](../indexer/) and [`infrastructure`](../infrastructure/) do that work.
- Wiring the modules together. [`app`](../app/) does that work.

## How it fits in

- `cli`, `graphql` and `legacy` depend on `core` at compile scope.
- `mcp` and `web` depend on `graphql`. They see `core` at runtime scope only, so a direct import of a `core` type is a compile error ([ADR 0003](../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md)).
- `legacy` does not depend on `graphql`. The frozen schema of the old backend is not the designed query contract ([`legacy`](./legacy/README.md)).
- A driving module never depends on another driving module, except that `mcp` and `web` depend on `graphql`.
- A driving module cannot depend on an indexer module, an infrastructure module or `app`. The rule `enforce-layer-rules` enforces the ban.

```mermaid
flowchart TB
    core["core"]
    cli["cli"]
    graphql["graphql"]
    legacy["legacy"]
    mcp["mcp"]
    web["web"]
    cli -->|run ports, run snapshot| core
    graphql -->|read ports| core
    legacy -->|read ports| core
    mcp --> graphql
    web --> graphql
```

## Where the code goes

- A command, a flag or an exit code goes in `cli`.
- A new field of the designed query contract goes in `graphql`.
- The HTTP route `/graphql` goes in `web`. The MCP wiring of the contract goes in `mcp`.
- A field that `binocular-frontend-new` already reads from the old backend goes in `legacy`.
- A configuration property goes in the module that uses the property, with its config class and its metadata entry ([`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties").

[`where-does-my-change-go.md`](../docs/architecture/where-does-my-change-go.md) lists more examples and counter-examples.

## Build and test

`mvn -pl driving -am test` builds the driving adapters with their upstream modules.

## Read next

- [`modules.md`](../docs/architecture/modules.md): the driving modules, their arrows and the decision "One query surface".
- [`ADR 0003`](../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md): the query contract and the thin transport mounts.
- [`ADR 0004`](../docs/adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md): the authentication of Readers.
- [`use-cases.md`](../docs/architecture/use-cases.md): the inbound ports that the driving adapters call.
