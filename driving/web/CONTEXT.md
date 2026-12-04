# CONTEXT — binocular-web

Maps HTTP transport vocabulary onto the glossary ([`../../CONTEXT.md`](../../CONTEXT.md));
introduces no domain terms. The GraphQL schema and its names are owned by
[`graphql`](../graphql/CONTEXT.md), not here.

- **mount**: this adapter's job — expose the shared query contract at `/graphql`.
- A Reader's JWT is validated at the HTTP layer before a request reaches the engine
  (ADR 0004).
