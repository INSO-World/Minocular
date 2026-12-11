# Kickoff plan

This file owns the steps of the kickoff. Decision (Product Owner, 2026-12-01): the contributors delete `kickoff.md` when each open item of `kickoff.md` is done or has an issue. Milestones and deferred decisions stay in [roadmap.md](./roadmap.md).

**Guiding rule.** Before code exists every decision costs the same to change. After code exists, the cost depends on the layer:

- **Expensive** (`core` and anything published): the stack, the domain model and glossary, Fact identity, module and port boundaries, the query contract, the store order. Settle these with the team before the first line. The section "Code before the pitch" holds the exception for v1.0.
- **Cheap**, because ports and contract suites isolate them: adapters, further providers, CLI flags, authorization depth. These are already parked in the roadmap's deferred decisions. The team only confirms that parking each one is safe.

Critical path: Phase 0 step 4 → D1, D3, G1, G2 → Phase 2 step 2 → pitch → Phase 4 → Phase 5 → Phase 6. Everything else runs in parallel.

### Code before the pitch

Decision (Product Owner, 2026-12-01): the contributors may write all code of v1.0, inside and outside `core`, before the pitch (Phase 3), before constraint C1 of [vision.md](./vision.md) is complete, and before the items D3, D4, D11 and G5 of Phase 1 are settled.

- An issue that depends on a question that a doc marks "Undecided:" waits for the answer ([engineering-practices.md](./engineering-practices.md), section "Definition of ready", row R3).
- The team settles item D11 before the first contributor adds a config class ([implementation/README.md](../architecture/implementation/README.md), section "Configuration properties"). Done on 2026-12-02: the Product Owner settled item D11.
- The team settles item D4 before step R2 of [roadmap.md](./roadmap.md) is done.
- The team settles item G5 before step R4 of [roadmap.md](./roadmap.md) starts.
- The feedback of the pitch changes code through the docs that own each decision.

## Phase 0: Make the repository honest

- [x] Commit `.github/` and `.gitignore`.
- [x] Decide whether `.idea/` and `.run/` are shared or ignored. Decision (Product Owner, 2026-12-02): git ignores `.idea/` and `.run/`, so the IDE settings and the run configurations stay on the machine of each contributor and are not pushed ([`.gitignore`](../../.gitignore)).
- [ ] Mark M0 progress in the roadmap: what is done and what is open. The Enforcer boundary rules already exist: `enforce-core-purity` in `core` and `enforce-layer-rules` in `driving`, `indexer` and `infrastructure`. [engineering-practices.md](./engineering-practices.md) also describes a gate that does not exist yet: `CODEOWNERS`. CI runs the `commit-format` workflow, the workflow `docs.yml`, which checks the docs, the workflow `ci.yml`, which runs ArchUnit, lint and the tests, and the workflow `pit.yml`, which runs PIT (Phase 6).
- [x] Decide where the repository lives, a private forge or `INSO-World` on GitHub. Colleagues' access and the CI platform depend on it. Decision (Product Owner, 2026-11-26): the repository lives in the GitHub organization `INSO-World`, and GitHub Actions is the CI platform. The move of the repository to `INSO-World` is still to do.
- [ ] Mark the old wiki page "Binocular — Hexagonal Architecture & Domain Model" as superseded, with a pointer to this repository.
- [x] Decide the status of the ADRs before the team review. Decision (Product Owner, 2026-11-26): ADRs 0001, 0002, 0003, 0005 and 0007 stay `accepted`, and a `feedback` issue of Phase 4 changes an accepted ADR through an amendment of the ADR. ADRs 0004 and 0006 stay `proposed` until v2.0 starts ([`2026-11-23-concept-review.md`](../review/2026-11-23-concept-review.md), decision 13a).

## Phase 1: Create the missing artifacts

### Documents

| # | Artifact | Home | Why it is needed |
|---|---|---|---|
| D1 | Project README: what, why, status, reading order | Done on 2026-11-25: [`README.md`](../../README.md), with the reading order in [`docs/README.md`](../README.md) | The single entry point |
| D2 | Why a new backend, goals, non-goals, users | Done on 2026-11-25 by a link: [`README.md`](../../README.md) links the section "Why a new backend" of [`vision.md`](./vision.md) | Why a rebuild instead of evolving the old ArangoDB Foxx backend |
| D3 | An ADR on the tech stack: Kotlin, JDK 25, Spring Boot outside `core`, Maven | Done on 2026-12-02: [ADR 0009](../adr/0009-tech-stack.md), status `accepted` | The most expensive decision. Considered options: TypeScript/Node (the old stack), Java, Gradle |
| D4 | Quality goals with numbers: the largest repository supported, the full-run time budget, the memory ceiling, store growth | `docs/architecture/quality-goals.md` | These drive batching and diff storage. No numbers exist yet |
| D5 | An example Project configuration: Sources and Ref selection | Done on 2026-12-02: [`implementation/README.md`](../architecture/implementation/README.md), section "Configuration properties" | `ProjectCatalog` is configuration only, so this is the M1 user contract |
| D6 | CLI sketch: `index` usage, the Run summary output, exit codes | Done on 2026-12-02 for v1.0: [`driving/cli/README.md`](../../driving/cli/README.md), sections "Exit codes" and "Commands and flags". Open: the names of the commands after v1.0, in the section "Commands after v1.0" of `driving/cli/README.md` | M1 scope. Researched in [run-feedback-patterns.md](../research/run-feedback-patterns.md). Requirement (Product Owner, 2026-11-26): the CLI shows the user the progress of the reading and then the progress of the Rebuild, for example as a progress bar in a terminal user interface ([`use-cases.md`](../architecture/use-cases.md), row "Follow a run's progress") |
| D7 | Invariants catalogue: each invariant, where it is enforced (type, `core` rule, store contract) and the test that proves it | Done on 2026-11-22: the index in [`domain-model.md`](../architecture/domain-model.md), section "Invariants"; each invariant in the doc of its domain area in [`domains/`](../architecture/domains/README.md). The columns "Where Binocular enforces the rule" and "Test that proves the rule" were confirmed on 2026-12-02 | The invariants were scattered across the ADRs, e.g. "at most one active run" and "a Checkpoint advances only after the whole walk of its Ref is loaded". Collected in one table, they are the M1 test list |
| D8 | Consistency boundaries: are Facts domain events, is an Indexing Run an aggregate, and is the appended batch the transactional unit? | Done on 2026-11-21: [`domain-model.md`](../architecture/domain-model.md), section "Consistency boundaries" | In an append-only model the aggregates are not obvious. Without one answer, every contributor models them differently |
| D9 | Error model: sealed result types or exceptions in `core`, mapped at each edge (CLI exit code, GraphQL error, MCP error) | Done on 2026-11-23: [ADR 0007](../adr/0007-error-model.md) | It shapes every port signature. [ports.md](../architecture/ports.md) already treats call outcomes as values; make that the general rule or reject it |
| D10 | Rules inside `core`:<br>- package layers (domain, application, ports) and the direction between them<br>- `core` does not log; it reports through the run snapshot<br>- time comes from an injected `Clock`<br>- every timestamp is an `Instant` in UTC | Done on 2026-11-23: [`core/README.md`](../../core/README.md), section "Rules inside `core`" | The Enforcer guards the module boundaries, but nothing guards the layering inside `core`. Observed Facts carry a timestamp, so tests need a controllable clock |
| D11 | Configuration conventions:<br>- the property namespace, e.g. `binocular.<module>.*`<br>- the Project and Source shape (D5)<br>- only `app` ships `application*.yaml`<br>- every Spring module ships a hand-written `META-INF/additional-spring-configuration-metadata.json`<br>- what a profile means | Done on 2026-12-02: [`implementation/README.md`](../architecture/implementation/README.md), section "Configuration properties", and [`app/CONTEXT.md`](../../app/CONTEXT.md) for the namespace and the profiles. The config classes and the metadata file were decided on 2026-11-30 | Property keys are a contract with operators. If several jars ship an `application.yaml`, only one is loaded and the others are silently ignored. The Spring configuration processor needs kapt in Kotlin, hence the hand-written metadata. `app/CONTEXT.md` defines a profile as a store and indexer wiring, not an environment, and the decision of 2026-12-02 keeps that meaning |
| D12 | Package naming:<br>- root `at.ac.inso.busy.binocular`, then the Maven module path (`core`, `indexer.git.gix`, `infrastructure.sql`, `driving.graphql`, `app`)<br>- the layer packages of D10 inside `core`<br>- in each adapter, a `mapping` package for provider-to-domain mapping and a `config` package for configuration properties | Done on 2026-11-23: [`implementation/README.md`](../architecture/implementation/README.md), section "Package names" | ArchUnit rules, the PIT scope and the configuration metadata all key on packages. Today PIT targets all of `at.ac.inso.busy.binocular.*`; a fixed `mapping` package lets it target only the mapping code, as [engineering-practices.md](./engineering-practices.md) intends |

### Diagrams

| # | Diagram | Home |
|---|---|---|
| G1 | Domain model (class or ER): Project, Source, Source kind, Provider, Provider instance, Ref, Ref selection, Index window, Source state, Checkpoint, Commit, Account, Issue, Change Request, Note, Pipeline Run, Fact (reported and observed), Baseline fact (an observed Fact), Truncated history, Current state, Mention, Link, Pseudonym. For each entity: its attributes, which of them are identifying attributes ([ADR 0006](../adr/0006-pseudonymization-layer.md), backlog item B2 in [story-map.md](./story-map.md)), and which of them a Baseline fact carries | Drawn on 2026-11-22 as a Proposal: [`domain-model.md`](../architecture/domain-model.md), section "Entities at a glance" |
| G2 | Worked example of Facts to Current state and Links, in three scenes:<br>1. An Issue is opened, relabelled, closed and reopened.<br>2. A Commit saying "fixes #12" is indexed before the Issue, and the Link appears once the Issue arrives.<br>3. One Commit in an origin and its fork gives two Facts. | Done on 2026-11-22: [`domain-model.md`](../architecture/domain-model.md), section "Worked example" |
| G3 | Run lifecycle (state diagram): Started, then Completed, Cancelled, Failed or Interrupted, showing where Checkpoints advance | add to [indexing-run.md](../architecture/indexing-run.md) |
| G4 | Query path (sequence): Reader → `mcp` or `web` → token check in `app` (ADR 0004) → `graphql` → read ports, batched by id | `docs/architecture/query.md` |
| G5 | Deployment: one `app` jar, the `index` and `serve` commands, the external scheduler, the store options, where configuration and secrets live, the Legacy export feeding the demo page (goal G9 of [vision.md](./vision.md)) | `docs/architecture/deployment.md` |
| G6 | Old versus new architecture: what maps to what, and what the frontend sees | pitch slides only, not the repository |
| G7 | Context map:<br>- every provider adapter is an anti-corruption layer over its upstream system (git, GitHub, GitLab)<br>- the GraphQL contract is the published interface (open host service and published language)<br>- the frontend and the agent hosts are its downstream consumers | extend [context.md](../architecture/context.md) |

Deliberately not drawn yet: class diagrams of the ports, and component diagrams per module beyond the diagrams in the module READMEs. A module README holds a diagram only where an existing doc already describes the structure in words. Since 2026-12-02 the skeleton of `core` compiles, and the interfaces in `core` own the port signatures: [use-cases.md](../architecture/use-cases.md) and [ports.md](../architecture/ports.md) mark their signatures as deprecated. The workflow `docs.yml` parses every Mermaid block with `mmdc` on each pull request; `python3 .agents/skills/write-docs/check_docs.py` does so locally.

## Phase 2: Test the expensive parts on paper

- [ ] Walk hard scenarios through G1 and G2, first alone and then with the team. A scenario that does not fit is a model change, and it is free now. Record the outcomes in G2, and add any new invariant to D7.
  - a force-push or rebase that removes Commits from a Ref
  - a deleted branch
  - a fork
  - an Issue transferred to another repository
  - a Change Request opened from a fork
  - a Pipeline Run attempted again
  - a rate limit hit in the middle of a run
  - a process killed in the middle of a batch
- [x] Settle the shape of the Fact identity scheme. The roadmap defers it to M1, but ADR 0002 makes the portable database schema a public, versioned contract. Bring 2–3 candidates; the old wiki's Source-scoped `(repositoryId, sha)` is one. Leave only the encoding to the M1 tests. Done on 2026-11-20 by the Product Owner: [`recording.md`](../architecture/domains/recording.md), section "Fact identity". The Product Owner decided the encoding of the value digest on 2026-12-02 and on 2026-12-09: [`recording.md`](../architecture/domains/recording.md), section "Encoding a value for its digest".
- [ ] List the GraphQL queries `binocular-frontend-new` sends today. Compatibility is deferred to M4, but if the old schema constrains the contract, learning that at M4 is expensive.

## Phase 3: The pitch

- [ ] Send the pre-read 2–3 days ahead: D1, the root [CONTEXT.md](../../CONTEXT.md), and G1 with G2. Nothing else.
- [ ] Run the session, about 90 minutes:

  | Minutes | Topic |
  |---|---|
  | 10 | Why a new backend |
  | 15 | The domain language, walked through G1 |
  | 15 | G2 and the hard scenarios |
  | 15 | Architecture: context, modules, indexing run, query path |
  | 5 | Roadmap: what exists and what is planned |
  | 30 | The questions below |

- [ ] Open one issue labelled `feedback` per point, during the session.

Questions to bring:

1. Which analyses are needed first? Several roadmap items wait for "a named analysis".
2. A Project is a set of Sources, and Accounts stay separate until Person merging, which the roadmap defers to after M3. Does that block anyone's research?
3. The tech-stack ADR (D3, [ADR 0009](../adr/0009-tech-stack.md)): can every contributor work in Kotlin on the JVM? Settled on 2026-12-02 by the Product Owner: ADR 0009 is `accepted`, and the pitch collects feedback on the decision.
4. The store order is SQLite, then PostgreSQL, then ArangoDB at M5. Does anyone need ArangoDB earlier, for the frontend or for existing data? Settled by the review meeting of 2026-11-24: the store is SQLite until SQLite shows a problem, and ArangoDB is deprecated and read-only ([roadmap.md](./roadmap.md), section "Settled by the review meeting of 2026-11-24").
5. Should the frontend adapt to the new contract, or should the contract mimic the old API? Settled by the vision round of 2026-11-13: the Legacy mount serves the frozen GraphQL schema of the old backend, and `binocular-frontend-new` stays unchanged ([roadmap.md](./roadmap.md), section "Settled by the vision round of 2026-11-13 and the review rounds of 2026-11-14").
6. Test-first, the coverage minimums and mutation testing: is that the right strictness for student contributors?
7. Should MCP queries (M1b) really come before the web API (M4)? Settled by the vision round of 2026-11-13: the Legacy mount comes first, in v1.0, and the `mcp` mount comes in v2.0 ([roadmap.md](./roadmap.md), section "Milestones of 2026-11-12", row M1b, and section "Settled by the vision round of 2026-11-13 and the review rounds of 2026-11-14").
8. Which Fact identity candidate? Settled on 2026-11-20 by the Product Owner ([`recording.md`](../architecture/domains/recording.md), section "Fact identity").
9. What is missing from [use-cases.md](../architecture/use-cases.md)?
10. Error model (D9): result types or exceptions in `core`? Settled on 2026-11-23: [ADR 0007](../adr/0007-error-model.md).
11. Configuration and package conventions (D11, D12): do the property namespace, the meaning of a profile, and the package layout fit how the team works?

## Phase 4: Integrate the feedback

- [ ] Triage each `feedback` issue into one of four outcomes:
  - **It changes the model:** update the glossary or the diagram.
  - **It changes a decision:** amend the ADR or write a new one, and record rejected alternatives under "Considered options".
  - **It can wait:** add it to the roadmap's deferred decisions, with its trigger.
  - **It is rejected:** answer on the issue with the reason.
- [ ] Send all changes back as one pull request. Approve it asynchronously, or in a 30-minute follow-up.

## Phase 5: Team and process

Record the outcomes in [engineering-practices.md](./engineering-practices.md), which owns the working agreements.

- [ ] Assign the roles: Product Owner, facilitator, developers. Derive `CODEOWNERS` for `core` and the documentation from them.
- [ ] Agree the cadence. The suggestion is Scrum with 2-week sprints and a weekly meeting instead of dailies:
  - Every weekly walks the board, raises blockers and names decisions that are needed.
  - Every second weekly is also the sprint boundary: review, retrospective, planning.
  - Short status comments on issues replace the daily update.
- [x] Add a Definition of Ready next to the Definition of done: acceptance criteria written in glossary terms, a milestone, and no open blocking decision. Done on 2026-11-26 as a Proposal: [`engineering-practices.md`](./engineering-practices.md), section "Definition of ready".
- [ ] Set up the forge:
  - milestones that follow the releases and the steps of [roadmap.md](./roadmap.md)
  - labels: type, module, `feedback`, `decision-needed`
  - issue templates: feature, ADR proposal, research
  - branch protection: one approving review and green CI

## Phase 6: Finish M0, then the first line of code

The M0 tooling must exist before the first domain change, so that the first pull request already runs against real gates.

- [x] A CI workflow that runs `mvn verify`, the pull-request title lint and the documentation checks. Done on 2026-11-23 except the documentation checks: [`ci.yml`](../../.github/workflows/ci.yml). Done on 2026-12-01 for the documentation checks, in a workflow of their own: [`docs.yml`](../../.github/workflows/docs.yml).
- [x] ArchUnit rules derived from D10 and D12 as refined in Phase 4: the layering inside `core`, the package naming, and no Spring in `core`. They are written only after the team review, so that they encode the agreed conventions instead of the first draft. Done on 2026-11-23, before the team review, on the decision of the Product Owner: `ArchitectureRules` in the tests of `app`. Maven Enforcer (`enforce-core-purity`) keeps Spring out of `core`, so no ArchUnit rule repeats that ban.
- [x] A CI job that runs PIT by the rules of [engineering-practices.md](./engineering-practices.md), section "Testing". The job exists before the first pull request that adds code to `core` or to a mapping package. Done on 2026-11-26: [`pit.yml`](../../.github/workflows/pit.yml).
- [ ] A test in each Spring module: every property bound by a configuration-properties class has an entry in that module's configuration metadata ([`implementation/README.md`](../architecture/implementation/README.md), section "Configuration properties", rule 3).
- [x] The documentation check script. Done on 2026-11-25: [`check_docs.py`](../../.agents/skills/write-docs/check_docs.py) in the skill `write-docs`. Since 2026-12-01 the workflow [`docs.yml`](../../.github/workflows/docs.yml) runs the script on each pull request.
- [x] Verify once that Claude Code reads the module-level `AGENTS.md` through the `@AGENTS.md` import of each `CLAUDE.md`. Done on 2026-11-25: a fresh Claude Code session in `indexer/github` loaded the README through `CLAUDE.md` and `AGENTS.md`.
- [ ] Break M1 into issues. Choose the test fixture repositories: a small generated one plus one real one.
- [ ] Plan sprint 1. Decision (Product Owner, 2026-11-26): the first issue of sprint 1 builds the skeleton of `core`: the packages of the domain areas, the port interfaces and the types in the signatures of the port interfaces, without the implementation. Changed on 2026-11-27 by [ADR 0008](../adr/0008-entity-classes-and-the-iid.md): the skeleton also holds one class for each kind of entity of [`domain-model.md`](../architecture/domain-model.md), with its key as the nested type `Key`. The skeleton starts before the pitch of Phase 3, and the feedback of the pitch changes the skeleton through the docs that own each decision.
