# Access

> Domain area `access` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), Reader. Ports ([`ports.md`](../ports.md)): none of its own; a Reader reaches the read ports through the query contract. The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `access` decides who may read the query surface and who may start an Indexing Run through the command endpoint.

## Where the rules are

- The query contract and its mounts: [ADR 0003](../../adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md).
- OAuth 2.1, the JWT and the Readers of the query surface: [ADR 0004](../../adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md).
- The command endpoint that starts an Indexing Run, and which Reader may call the command endpoint: [`use-cases.md`](../use-cases.md), the decision on backlog item B20 below the table "Inbound use cases".
