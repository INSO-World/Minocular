# binocular-core-testkit
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../AGENTS.md) says under "The code agrees with the docs".

- [`ports.md`](../docs/architecture/ports.md): section "The ports and their contract suites": the column "The suite proves" is the content of each contract suite.
- [`domain-model.md`](../docs/architecture/domain-model.md): section "Invariants": the index of the invariants; the column "Test that proves the rule" of each domain-area doc names the test of each invariant.

## Vocabulary

No domain vocabulary; it only reuses the terms of the ports it tests.
[`CONTEXT.md`](./CONTEXT.md) notes the one or two suite-level conventions.
