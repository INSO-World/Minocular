# CONTEXT — binocular-app

No domain terms — that is `core`'s job and the Glossary's
([`../CONTEXT.md`](../CONTEXT.md)). This module owns runtime-configuration vocabulary:

- **command**: the operation chosen at the command line: `index` starts an Indexing Run,
  `serve` serves the query surface. Proposal (`docs/project/vision.md`, goal G9): from
  v1.1 a command writes the Legacy export of one Project to a file by calling
  `driving/legacy`; the code of `driving/legacy` also serves `GET /api/db-export`; the
  name of the command is undecided and belongs to `driving/cli/README.md`. Proposal ([ADR 0006](../docs/adr/0006-pseudonymization-layer.md)):
  a command that exports a portable database file and a command that generates a
  Pseudonymization key; their names belong to `driving/cli/README.md`. Defined by the
  driving adapters; selected here.
- **profile**: the Spring Boot profile (`application.yaml`) that selects a concrete store
  and indexer wiring. The same `core` behaviour runs under any wiring. Decision (Product
  Owner, 2026-12-02): a profile selects wiring only; it never holds a Project, a Source, a
  secret or an environment assumption.
- **namespace**: the prefix `binocular.` that every Binocular setting carries
  (`docs/architecture/implementation/README.md`, section "Configuration properties",
  decision of 2026-12-02). Each module reads only the part below its own name; the Projects live under
  `binocular.projects[]`.
- **environment placeholder**: the `${NAME}` form in which a secret enters the
  configuration, for example `${BINOCULAR_GITHUB_TOKEN}`; one variable per Provider, named
  `BINOCULAR_<PROVIDER>_TOKEN`. Spring resolves the placeholder; no code reads an
  environment variable itself (`docs/architecture/implementation/README.md`, section
  "Configuration properties", rule 4).
