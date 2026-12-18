# Binocular

Binocular mirrors software-engineering data — version control (VCS), issue tracking (ITS)
and CI — from external systems into a store, as an append-only Fact log with projections.
Hexagonal architecture with DDD; one bounded context lives in a single framework-free
`core`. The shared domain language is the glossary: [`CONTEXT.md`](./CONTEXT.md).

**Phase: building v1.0.** `core` and `core-testkit` hold the skeleton: packages, port interfaces, the types in
the port signatures and the contract classes. The contributors may write all code of v1.0
([`kickoff.md`](./docs/project/kickoff.md), section "Code before the pitch"). A module without a `src/`
folder has no code yet; `app/src/test` holds the ArchUnit test. Docs follow the writing rules of the
skill `write-docs` ([`SKILL.md`](./.agents/skills/write-docs/SKILL.md)). Gates that are planned but not built
are listed in [`docs/project/kickoff.md`](./docs/project/kickoff.md).
CI is GitHub Actions: [`ci.yml`](./.github/workflows/ci.yml) runs ArchUnit and lint, then the
unit tests per module, then the integration tests, and beside them the gitleaks secret scan of
every commit; `commit-format.yml` checks the commit format; `branch-name.yml` checks branch names;
`docs.yml` checks the docs of each pull
request; `pit.yml` runs PIT on the changed classes of each pull request and on all target classes every night.

## Work here

- **Build & test everything:** `mvn verify` (or `./mvnw verify`, which pins the Maven version CI uses) — the one local gate. It runs the tests, Maven
  Enforcer, JaCoCo and the ktlint format check (`mvn spotless:apply` fixes format). The
  `enforce-environment` rule fails the build below Java 25 or Maven 3.9.0.
  `mvn -pl <module> test` for a module (add `-am` to build its upstream deps),
  `-Dtest=Name` for one test class.
- **Pre-commit hook:** `.githooks/pre-commit` runs gitleaks on the staged changes (the
  profile `gitleaks` of the root pom downloads the pinned binary, nothing to install), then
  spotless/ktlint on staged Kotlin files (formats, re-stages, blocks what it can't fix, and blocks
  a commit that formatting left empty). Any `mvn` run installs it via
  `core.hooksPath`; details in
  [`engineering-practices.md`](./docs/project/engineering-practices.md).
- **Starting work:** the skill `refine-issue` drafts a ready issue, which a human enters on
  GitHub, and the skill `implement-feature` builds a feature against the definition of done. The
  points of both live in
  [`engineering-practices.md`](./docs/project/engineering-practices.md).
- **Submitting work:** the skill `complete-ticket` runs the gate and the reviews by fresh agents,
  commits and opens a draft PR into `develop`. Skills live in `.agents/skills/`; run
  `.agents/link-skills.sh` after cloning, and after a new skill arrives, so Claude Code finds them.
- **Writing docs:** invoke the skill `write-docs` first. `python3 .agents/skills/write-docs/check_docs.py` runs the doc checks of `docs.yml`: links, the files of
  each module, the imports, the module diagram and Mermaid blocks.
- **Mutation testing** (core and the adapters' mapping packages):
  `mvn org.pitest:pitest-maven:mutationCoverage`.
- **Architecture is compiled, not agreed.** Every module depends only on `core` (and
  `core-testkit` in test scope); `app` composes the rest. Maven Enforcer enforces it — if
  it breaks, fix the build, not this file. Reasoning in [`docs/adr/0001`](./docs/adr/0001-hexagonal-architecture-single-core.md).
- **The code agrees with the docs.** Before changing a module, read its
  `README.md` (its `AGENTS.md` imports it) and the docs its `AGENTS.md` lists under "Docs". Never write code the docs do not allow — ask first. If
  code and docs disagree, that is a major bug: change neither, stop the work that depends on
  it, write a drift report and let a judge decide which side is wrong. The procedure is
  [`engineering-practices.md`](./docs/project/engineering-practices.md),
  section "Drift between the docs and the code".
- **A setting has one path.** Every setting goes through a config class in the package `config` of its module and through an entry in the module's
  `META-INF/additional-spring-configuration-metadata.json`. Before you add, rename, remove or read a setting in any module, read
  [`implementation/README.md`](./docs/architecture/implementation/README.md), section "Configuration properties".
- **Diagrams move with the build.** Changing a module or a port means updating
  the matching diagram in [`docs/architecture/`](./docs/architecture/), and in the `README.md` of the module,
  in the same change.

## Where things are owned — do not duplicate

| What | Single home |
|---|---|
| Domain language, shared glossary | [`CONTEXT.md`](./CONTEXT.md) at the root plus each module's own `CONTEXT.md` |
| Rules of each domain area of `core`, and the decision tree that assigns a change to a domain area | [`docs/architecture/domains/`](./docs/architecture/domains/README.md), one file per domain area; the parts that span the domain areas, with the index of the invariants, in [`domain-model.md`](./docs/architecture/domain-model.md) |
| Technical topics of the backend and the home of each | [`docs/architecture/implementation/README.md`](./docs/architecture/implementation/README.md) |
| Module names, list and dependency edges | [`docs/architecture/modules.md`](./docs/architecture/modules.md) is the design; the `pom.xml` files implement it, and every pom module must appear there |
| Configuration properties: config classes, the metadata file, how a setting reaches the code | [`docs/architecture/implementation/README.md`](./docs/architecture/implementation/README.md), section "Configuration properties" |
| Decisions and their rationale | [`docs/adr/`](./docs/adr/) |
| Architecture views that span modules (Mermaid) | [`docs/architecture/`](./docs/architecture/) |
| What a module is, what it does and does not do, where its code goes, how to build and test it, every rule that people and agents share, and the diagrams of the inside of the module | The `README.md` of the module. The module `AGENTS.md` imports it with `@README.md`, so agents load it too. |
| Where to start reading, and what each folder of `docs/` holds | [`README.md`](./README.md) and [`docs/README.md`](./docs/README.md); both link and own no decision |
| Working agreements: commit format, testing, definition of ready, definition of done, the short names of the people who propose or decide | [`docs/project/engineering-practices.md`](./docs/project/engineering-practices.md) |
| Roadmap and phased plan | [`docs/project/roadmap.md`](./docs/project/roadmap.md); the kickoff steps in [`docs/project/kickoff.md`](./docs/project/kickoff.md) until each open item is done or has an issue |
| Product vision, stakeholders, story map and rough backlog | [`docs/project/vision.md`](./docs/project/vision.md), [`stakeholders.md`](./docs/project/stakeholders.md), [`story-map.md`](./docs/project/story-map.md) |
| Rules for writing docs: precise, unambiguous wording, STE for human-facing files, where a doc goes, the doc checks | The skill `write-docs`: [`SKILL.md`](./.agents/skills/write-docs/SKILL.md) |
| How to contribute (entry point; links the rules, owns none) | [`CONTRIBUTING.md`](./CONTRIBUTING.md) |
| Enforced rules (any rule you could restate as prose) | Maven Enforcer: `enforce-core-purity` in `core`, `enforce-layer-rules` in `driving`, `indexer` and `infrastructure` |

## Conventions at a glance

- **Commit and PR titles:** `#<issue id> <type>(<scope>)?: <description>`. The full set of
  rules — the `#0` placeholder, `#42 feat(core): …` — lives in
  [`engineering-practices.md`](./docs/project/engineering-practices.md), not here.
- The glossary file is always named **`CONTEXT.md`**, never `GLOSSARY.md`.
- Every module ships its own `README.md`, `AGENTS.md` and `CONTEXT.md`. The `AGENTS.md` starts with the import
  `@README.md` and keeps the sections "Docs" and "Vocabulary". The `CLAUDE.md` beside them is
  a regular file that contains only `@AGENTS.md`, which Claude Code resolves as an import on every OS. Read a module's `CONTEXT.md` for its provider→domain
  mapping or module-specific vocabulary.
- **Dependency versions are latest-first.** When adding any dependency, plugin or extension
  to a `pom.xml`, check Maven Central for the latest release and use it. An older version
  is allowed only with a one-line justification in the commit body (e.g. a required
  minimum, a known regression upstream). Renovate ([`.github/renovate.jsonc`](./.github/renovate.jsonc))
  keeps existing versions current afterwards: every Monday before 06:00 Vienna time it opens
  update PRs against `develop`, and automerges minor and patch updates once
  [`ci.yml`](./.github/workflows/ci.yml) passes.
