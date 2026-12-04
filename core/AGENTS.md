# binocular-core
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../AGENTS.md) says under "The code agrees with the docs".

- [`docs/architecture/domains/`](../docs/architecture/domains/README.md): the rules of each domain area; the code of a domain area follows the doc of the domain area.
- [`domain-model.md`](../docs/architecture/domain-model.md): the key of an entity, the entities at a glance, the index of the invariants and the consistency boundaries.
- [`ports.md`](../docs/architecture/ports.md): what each outbound port that `core` defines must do, and what the contract suite of each port proves. The port signatures on the page are deprecated: the interfaces in `core` own them, so a signature that differs from the page is no drift.
- [`use-cases.md`](../docs/architecture/use-cases.md): section "Inbound use cases": what each inbound port of `core` must do. The signatures on the page are deprecated: the interfaces in `core` own them, so a signature that differs from the page is no drift.
- [`indexing-run.md`](../docs/architecture/indexing-run.md): the flow of one Indexing Run through `core`.
- [ADR 0007](../docs/adr/0007-error-model.md): the error model, sealed results for expected outcomes and exceptions for failures.
- [ADR 0008](../docs/adr/0008-entity-classes-and-the-iid.md): one class for each kind of entity, its nested `Key` and its iid.
- [ADR 0009](../docs/adr/0009-tech-stack.md), decision 5: coroutines in `core` and blocking ports.
- [`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties": read it before you add, rename, remove or read a setting. It names the config class, the metadata file and the one path of a setting into the code.

## Vocabulary

New domain terms go in the shared glossary, not here. Read
[`CONTEXT.md`](./CONTEXT.md) for the terms this module owns beyond the glossary.
