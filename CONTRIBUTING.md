# Contributing to Binocular

This file is the entry point. The rules live elsewhere and are linked, not repeated.

## First steps

1. Clone the repository and run `mvn verify` once. It installs the git hooks, the commit
   message template and `core.commentChar`. To install only the hooks right away:
   `git config core.hooksPath .githooks`.
2. Read [`README.md`](./README.md) and [`docs/README.md`](./docs/README.md) first. Then read the
   `README.md` of the module you touch, and [`CONTEXT.md`](./CONTEXT.md) for the shared vocabulary.

## Flow

Start from an issue, work on a short-lived branch, open a pull request into `develop`. A pull
request needs one approving review and a green CI run, and is squash-merged. Details:
[`docs/project/engineering-practices.md`](./docs/project/engineering-practices.md).

## Commit messages

Every commit and the pull request title use this format (`#0` if there is no issue):

```
#42 feat(core): add checkpoint types
```

The local `commit-msg` hook and the `commit-format` CI check reject anything else. Types and
exceptions are in the
[engineering practices](./docs/project/engineering-practices.md#commits-and-pull-request-titles).
`git commit --no-verify` skips only the local hook, not CI.

## Before you open a pull request

- `mvn verify` is green. It is the one gate; `mvn spotless:apply` fixes formatting.
- A change to a module or a port updates the matching diagram in
  [`docs/architecture/`](./docs/architecture/) and in the `README.md` of the module, in the same change.
- A new, renamed or removed setting changes its config class and its entry in
  `META-INF/additional-spring-configuration-metadata.json`, in the same change:
  [`implementation/README.md`](./docs/architecture/implementation/README.md), section "Configuration properties".
- A change to a doc follows the skill `write-docs`. Run `python3 .agents/skills/write-docs/check_docs.py` and fix what it reports.
- A hard-to-reverse decision gets an ADR in [`docs/adr/`](./docs/adr/).

## Licence

MIT. Contributions come in under the same licence; there is no CLA.
