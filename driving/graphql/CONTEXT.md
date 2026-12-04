# CONTEXT — binocular-graphql

Owns the query-contract vocabulary. Every entity noun (Project, Issue, Link, Commit, …)
comes unchanged from the shared glossary ([`../../CONTEXT.md`](../../CONTEXT.md)).

- **query contract**: the GraphQL SDL of what may be read. Public like the portable
  database schema — changing it is a versioned, consumer-visible act (ADR 0003).
- **read-only by construction**: the schema exposes queries only; no Mutation or
  Subscription types exist yet, so M1b's read-only rule is structural, not an enforcement.
- "SDL", "resolver": GraphQL internals, not domain vocabulary.
