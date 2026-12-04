---
status: accepted
---

# GraphQL is the single query contract; transports are thin mounts

Every consumer of Binocular's data — the existing frontend, agent hosts over MCP, later
the IntelliJ plugin — needs the same read access. Instead of one API per consumer there is
one query contract: GraphQL. Its schema and engine live in the driving module `graphql`,
which implements the query surface over the read ports of `core`. Transports are thin
mounts over it: `mcp` exposes the contract to agent hosts now, and `web` will mount
`/graphql` for the frontend. Sibling driving adapters share a mechanics module rather than
each other — the `indexer/http` precedent, so `mcp` and `web` never know about one
another.

GraphQL is the current contract, not a permanent fixture. The seam is the read ports of
`core`: if a different query technology (RDF with SPARQL, for example) is wanted later, it
arrives as a sibling mechanics module and replacing the contract is handled as the
consumer-visible, versioned change it is. We deliberately do not build a
query-technology-agnostic abstraction over GraphQL — there is no second technology to pay
for.

Consequences: the schema (SDL) is a public contract, versioned like the portable database
schema; the MCP adapter's surface is one tool that executes the contract plus the schema as
a resource, so there is no hand-rolled tool list to keep in sync; read-only at first is
structural, because the schema defines no mutations; `web` at M4 shrinks to mounting the
engine and validating the schema against the existing frontend.

Considered options: per-entity hand-rolled MCP tools (a second query surface to keep in
sync — fails DRY); `mcp` depending on `web` (sibling coupling across the layer rule); an
abstraction layer over query technologies now (speculative generality); SPARQL from day
one (no consumer asks for it yet).
