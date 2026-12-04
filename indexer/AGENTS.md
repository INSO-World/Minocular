# binocular-indexer
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../AGENTS.md) says under "The code agrees with the docs".

- [`ports.md`](../docs/architecture/ports.md): sections "The ports and their contract suites" and "Decisions this view fixes": `core` pulls batches, an indexer never pushes, and call outcomes are values.
- [`recording.md`](../docs/architecture/domains/recording.md): how one statement of a Source becomes a Fact: Reported fact or Observed fact, and the storing of every Provider attribute.
- [`accounts.md`](../docs/architecture/domains/accounts.md): how an indexer states the people of a Source, and which whitespace an Indexing Run removes.
- [`indexing.md`](../docs/architecture/domains/indexing.md): the Index window that cuts what an indexer reads (invariants 17 and 18).
- [`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties": read it before you add, rename, remove or read a setting. It names the config class, the metadata file and the one path of a setting into the code.

## Vocabulary

Each provider's `CONTEXT.md` maps that vendor's wording to the glossary. The `git` family
shares one mapping in [`git/CONTEXT.md`](./git/CONTEXT.md).
