# indexer/git/gix

`gix` reads git repositories and computes diff hunks. The module uses gix (gitoxide), bound to Kotlin with UniFFI.

## Responsible for

- The port `VcsSource`: listing the Refs and walking one Ref since its Checkpoint ([`ports.md`](../../../docs/architecture/ports.md)).
- The port `DiffEngine`: computing the diff hunks of two Blobs with `histogram` or `myers` ([`vcs.md`](../../../docs/architecture/domains/vcs.md), section "Commit, File, File change and Blob", point 5).
- Being the only git indexer. The review meeting of 2026-11-24 settled the decision ([`roadmap.md`](../../../docs/project/roadmap.md), section "Settled by the review meeting of 2026-11-24").

## Not responsible for

- The Ownership of a file. `core` computes the Ownership from the diff hunks ([`CONTEXT.md`](../../../CONTEXT.md), Ownership).
- Data of a Provider such as Issues or Pipeline Runs. The modules [`github`](../../github/) and [`gitlab`](../../gitlab/) read that data.
- HTTP. Git is not HTTP.

## How it fits in

- `gix` depends only on `core`.
- `gix` passes the contract suites of `VcsSource` and `DiffEngine` from `core-testkit`.

## Where the code goes

Goes in `gix`:

- Reading the history of a git repository.
- Computing diff hunks.
- A configuration property that only `gix` uses, with its config class and its metadata entry ([`implementation/README.md`](../../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `gix`:

- The computation of the Ownership belongs in `core`, domain area `vcs`.

The git words map to glossary terms in [`../CONTEXT.md`](../CONTEXT.md). `gix` has no vocabulary of its own. [`where-does-my-change-go.md`](../../../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl indexer/git/gix test` runs the tests against real local fixture repositories. The tests do not use a remote.

## Read next

- [`facts-by-example.md`](./docs/facts-by-example.md): one Commit from the git repository to the Facts in the store.
- [`ports.md`](../../../docs/architecture/ports.md): the rows `VcsSource` and `DiffEngine`.
- [`vcs.md`](../../../docs/architecture/domains/vcs.md): the rules of the domain area `vcs`.
- [`../CONTEXT.md`](../CONTEXT.md): the git words and their glossary terms.
- [`roadmap.md`](../../../docs/project/roadmap.md): the decision of the review meeting of 2026-11-24.
