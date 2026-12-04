# binocular-infrastructure
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../AGENTS.md) says under "The code agrees with the docs".

- [`ports.md`](../docs/architecture/ports.md): the rows `FactLog`, `RunRegistry` and read ports, and what the store contract suites prove.
- [`domain-model.md`](../docs/architecture/domain-model.md): section "Consistency boundaries": the appended batch as the transactional unit, and the Indexing Run as the only aggregate.
- [`recording.md`](../docs/architecture/domains/recording.md): the Fact identity and the fields of a Fact that a store keeps.
- [`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties": read it before you add, rename, remove or read a setting. It names the config class, the metadata file and the one path of a setting into the code.

## Vocabulary

Stores keep the domain language but add storage mechanics. The `CONTEXT.md` of `arangodb`
records the storage-model vocabulary of `arangodb`. The `CONTEXT.md` of `sql` adds no
domain terms. The portable-database convention lives in the README of `sql`.
