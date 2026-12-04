# binocular-indexer-gitlab
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../../AGENTS.md) says under "The code agrees with the docs". The docs in the section "Docs" of [`indexer/AGENTS.md`](../AGENTS.md) apply as well.

- [`facts-by-example.md`](./docs/facts-by-example.md): one Issue from the answers of GitLab to the Facts in the store.
- [`its.md`](../../docs/architecture/domains/its.md): the Issues, Change Requests, Notes, Milestones, Sprints and Labels that an ITS Source states.
- [`ci.md`](../../docs/architecture/domains/ci.md): the Pipeline Runs, Pipeline Jobs and Test results that a CI Source states.
- [`links.md`](../../docs/architecture/domains/links.md): section "Mention": the Mentions that `MentionFinder` finds.
- [`compatibility.md`](../../docs/architecture/domains/compatibility.md): Proposal (goal G15): the GitLab archive.
- [`ports.md`](../../docs/architecture/ports.md): the rows `ItsSource`, `CiSource` and `MentionFinder`.

## Vocabulary

Its `CONTEXT.md` maps GitLab's wording to the glossary, onto exactly the same canonical
terms GitHub maps to (DRY: one canonical term per meaning, two providers).
