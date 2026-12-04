# CONTEXT — binocular-indexer-http

No domain terms — this module owns the transport vocabulary that several provider indexers
share, and the glossary ([`../../CONTEXT.md`](../../CONTEXT.md)) owns the domain.

- "pagination" and "rate limit" are transport mechanics, not domain state.
- The outcomes this layer returns are defined in `core`: `throttled until`, `unauthorized`,
  `unavailable`. Providers map their vendor's transport errors onto these; they never
  invent a domain outcome here.
- Why this module exists: provider indexers must not depend on each other (that coupling is
  not Maven-enforceable, so it is prevented structurally). Shared transport goes here
  instead of into a provider.
