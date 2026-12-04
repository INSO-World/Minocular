# binocular-cli
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../../AGENTS.md) says under "The code agrees with the docs". The docs in the section "Docs" of [`driving/AGENTS.md`](../AGENTS.md) apply as well.

- [`use-cases.md`](../../docs/architecture/use-cases.md): section "Inbound use cases": the inbound ports that the CLI calls to start, cancel and follow an Indexing Run.
- [`indexing.md`](../../docs/architecture/domains/indexing.md): what an Indexing Run is and how an Indexing Run starts, resumes, ends and resets.

## Vocabulary

Its `README.md` documents the exit codes and the `--json`/`--quiet` flags. This is the
same surface a later web or IntelliJ-plugin trigger will use, so keep it minimal and
schema-less by passing library classes from `core`. Its `CONTEXT.md` maps the process-level
vocabulary to the glossary.
