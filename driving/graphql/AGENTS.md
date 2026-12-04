# binocular-graphql
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../../AGENTS.md) says under "The code agrees with the docs". The docs in the section "Docs" of [`driving/AGENTS.md`](../AGENTS.md) apply as well.

- [`ports.md`](../../docs/architecture/ports.md): the read ports and the decision "Read ports batch by id".
- [`access.md`](../../docs/architecture/domains/access.md): who may read the query surface.
- [`pseudonymization.md`](../../docs/architecture/domains/pseudonymization.md): Proposal: the Pseudonymization layer between the engine and the read ports.

## Vocabulary

[`CONTEXT.md`](./CONTEXT.md) owns the query-contract vocabulary; every entity noun comes
from the shared glossary.
