# indexer/git

`indexer/git` groups the git indexer. The git indexer has one implementation, `gix`. The folder holds no code of its own.

## Responsible for

- Holding the module [`gix`](./gix/).
- The mapping of git words to glossary terms. [`CONTEXT.md`](./CONTEXT.md) holds the mapping, and `gix` uses the mapping.

## Not responsible for

- A second git implementation. The review meeting of 2026-11-24 removed the jgit implementation ([`roadmap.md`](../../docs/project/roadmap.md), section "Settled by the review meeting of 2026-11-24").
- HTTP. The git indexer does not use `indexer/http`, because git is not HTTP.

## How it fits in

- The git indexer depends only on `core`.
- The git indexer implements the ports `VcsSource` and `DiffEngine` ([`ports.md`](../../docs/architecture/ports.md)).

## Where the code goes

Code that reads git repositories or computes diff hunks goes in [`gix`](./gix/). [`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

The tests are in [`gix`](./gix/).

## Read next

- [`gix`](./gix/): the git indexer.
- [`vcs.md`](../../docs/architecture/domains/vcs.md): the Commits, Files, File changes, Blobs and Refs that a VCS Source states.
- [`ports.md`](../../docs/architecture/ports.md): the rows `VcsSource` and `DiffEngine`.
- [`CONTEXT.md`](./CONTEXT.md): the git words and their glossary terms.
