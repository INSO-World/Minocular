# binocular-driving
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../AGENTS.md) says under "The code agrees with the docs".

- [`modules.md`](../docs/architecture/modules.md): the driving modules, their edges and the decision "One query surface".
- [`ADR 0003`](../docs/adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md): the query contract and the thin transport mounts.
- [`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties": read it before you add, rename, remove or read a setting. It names the config class, the metadata file and the one path of a setting into the code.

## Vocabulary

The adapters contribute no domain terms. Each child's `CONTEXT.md` maps its
presentation/transport vocabulary to the glossary.
