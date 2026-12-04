# binocular-indexer-git-gix
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../../../AGENTS.md) says under "The code agrees with the docs". The docs in the section "Docs" of [`indexer/git/AGENTS.md`](../AGENTS.md) apply as well.

- [`facts-by-example.md`](./docs/facts-by-example.md): one Commit from the git repository to the Facts in the store.
- [`ports.md`](../../../docs/architecture/ports.md): the rows `VcsSource` and `DiffEngine`.
- [`vcs.md`](../../../docs/architecture/domains/vcs.md): section "Commit, File, File change and Blob", point 5: the diff hunks that `DiffEngine` computes.

## Vocabulary

Uses the git→domain mapping in `../CONTEXT.md`; nothing provider-specific of its own.
