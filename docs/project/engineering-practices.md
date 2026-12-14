# Engineering practices

How we work on Binocular. This file owns the working agreements. Numeric thresholds live in the parent `pom.xml`; decisions and their rationale live in `docs/adr/`; document ownership is defined in the root `AGENTS.md`.

## Workflow

- Short-lived branches, pull requests into `develop`, squash merge. A branch is named `feature/<issue id>`, for example `feature/42` for issue #42, or `fix/<issue id>` for a bug, or `docs/<issue id>` for a change of docs only; Renovate's branches are named `renovate/<update>`. The workflow [`branch-name.yml`](../../.github/workflows/branch-name.yml) fails a push to, or a pull request from, a branch with another name, and a pull request into `main` from a branch other than `develop`. Proposal (2026-11-26): nobody pushes to `develop` directly. Planned, not configured yet: the branch protection of `develop` on the forge.
- `main` takes changes only through a pull request from `develop`; nobody pushes to `main` directly. Decision (Product Owner, 2026-11-24). Planned, not configured yet: the branch protection of `main` on the forge.
- Proposal (2026-11-26): humans manage the issues on GitHub by hand: no CI job and no agent creates, edits or closes an issue. When a pull request into `develop` completes the work of an issue, the person who merges the pull request closes the issue, a sub-issue included. The text of a pull request that completes the work of an issue holds the line `Closes #<issue id>`.
- A pull request needs one approving review and a green CI run. Planned, not created yet ([`kickoff.md`](./kickoff.md), Phase 0): `CODEOWNERS` names the owners of `core` and of the documentation.
- Work is tracked in issues. Every change starts from an issue.

## Commits and pull request titles

Format: `#<issue id> <type>(<scope>)?: <description>`, for example `#42 feat(core): add checkpoint types`.

- Types: `feat`, `fix`, `refactor`, `docs`, `test`, `chore`, `perf`, `ci`.
- A change with no issue (a typo, a CI tweak) uses the explicit placeholder `#0`.
- **Every commit** and the **pull request title** must match. Decision (2026-11-30): a title that GitHub generates from the branch name, such as `Feature/42` from `feature/42`, counts as a match. A person who squash-merges a pull request with such a title writes the squash commit message in the commit format. Messages git generates (`Merge`, `Revert`, `fixup!`, `squash!`, `amend!`) are exempt.
- Enforced twice, by the same script (`.githooks/commit-msg`, the single home of the format regex): locally by the commit-msg hook, and in CI by the `commit-format` workflow, which checks the PR title and every commit in the PR. CI is the authority; the local hook is fast feedback.
- The build also sets `commit.template` (`.gitmessage`) and `core.commentChar` to `;`, so the editor shows the format and `#<issue id>` is not stripped as a comment. Without the build, set `git config core.commentChar ';'` or commit with `-m`.
- Commits already on `main` before this rule (`#0: …`, no type) are not rewritten.

## Git hooks

Any `mvn` run installs the hooks by setting `core.hooksPath` (git-build-hook-maven-plugin), so
they activate after the first build; a fresh clone can also opt in immediately with
`git config core.hooksPath .githooks`. Hooks are fast feedback, not a gate — `mvn verify` and
CI stay the authority, and `git commit --no-verify` skips them.

- `.githooks/pre-commit` first blocks a commit on a branch with a name that `branch-name.yml` fails, except on `main` and `develop`.
- `.githooks/pre-commit` then runs gitleaks on the staged changes and blocks the commit when
  gitleaks finds a secret. The profile `gitleaks` of the root `pom.xml` downloads the gitleaks
  release that the root `pom.xml` pins, checks the sha256 of the download and runs gitleaks, so
  no contributor installs gitleaks. The first commit after a `mvn clean` or a fresh clone
  downloads gitleaks again from GitHub when the Maven cache in `~/.m2` does not hold the download.
- `.githooks/pre-commit` then runs ktlint (via spotless, at the ktlint version that the root `pom.xml` pins for CI too) on staged
  Kotlin files: it formats them, re-stages them, and blocks the commit if violations remain
  that formatting cannot fix. Note: it re-stages whole files, so partially staged hunks
  (`git add -p`) are committed in full.
- `.githooks/pre-commit` also blocks the commit when the ktlint formatting reverts every staged
  change, because git would otherwise record an empty commit.
- `.githooks/commit-msg` rejects a commit whose first line does not follow the commit format.

## Testing

- Each module is primarily unit-tested, to framework-grade quality. Contract tests (from `core-testkit`) are the integration tests of the adapters: every implementation of a port passes the same suite.
- Tests come first: write the failing test, make it pass, refactor. CI cannot prove that a test was written first. It enforces the outcomes below, and test-first stays a working rule that reviewers check.
- Gates, all run by `mvn verify`:
  - Line coverage and branch coverage must meet the minimum set in the parent `pom.xml`. We name the metrics explicitly and do not use "C0/C1/C3" labels, because those are not consistently defined.
- Mutation testing (PIT). PIT changes a copy of the code on purpose; such a changed copy is a mutant, and a test kills a mutant by failing.
  - PIT applies to `core` and to the mapping packages of the adapters. The PIT threshold only ever goes up.
  - `mvn verify` does not run PIT. `mvn org.pitest:pitest-maven:mutationCoverage` runs PIT.
  - The GitHub workflow [`pit.yml`](../../.github/workflows/pit.yml) runs PIT on the changed classes of each pull request that touches `core` or a mapping package, and runs PIT on all target classes of `develop` every night at 02:00 UTC.
  - Proposal (2026-11-26): the PIT job fails a pull request when the tests kill a smaller share of the mutants in the changed classes than the percentage `pitest.mutation.threshold` of the parent `pom.xml`. Only the `pom.xml` holds the number; the pull request that added the PIT job set the number on 2026-11-26.
- Adapters are tested against the real technology: embedded SQLite, and Testcontainers for PostgreSQL and for the read-only ArangoDB store.
- Decision (review meeting, 2026-11-24): every Provider adapter (`github`, `gitlab`, and later `jira`) passes one shared integration suite per Source port, and every store adapter (`sql`, and the read ports of `arangodb`) passes one shared store suite, both from `core-testkit`. A behaviour that only one Provider or one store has, such as the GitLab rule that a retried job gets a new id, is tested by a separate integration test in the module of that adapter. Each separate test must be documented: the test names the special case and the reason the shared suite cannot cover the special case, and the section "Build and test" of the module's `README.md` lists each separate test.
- A unit test class is named `*Test` and runs in the phase `test` (surefire). An integration test class is named `*IT` and runs in the phase `verify` (failsafe), after the unit tests of its module.
- The GitHub workflow [`ci.yml`](../../.github/workflows/ci.yml) runs the gates in three stages, and each stage runs only when the stage before it passed: first the job `lint` runs ktlint and the Enforcer rules while the job `archunit` runs the ArchUnit tests; then the job `unit` runs the unit tests and the coverage gate of each module, one matrix entry per module; the job `integration` runs every `*IT` of the reactor.
- Beside the three stages, the job `gitleaks` of [`ci.yml`](../../.github/workflows/ci.yml) scans every commit of the history for secrets with the default rules of gitleaks and fails when gitleaks reports a finding. `mvn -N -Pgitleaks validate` runs the scan of the job `gitleaks` locally. Proposal (2026-11-26): when gitleaks reports a real secret, the owner of the secret revokes the secret before anybody changes `.gitleaksignore`. `.gitleaksignore` holds one fingerprint for each finding that a human marked as a false positive or as a revoked secret.
- Decision (Product Owner, 2026-12-02): the Parity test is a test of the Legacy mount in `driving/legacy` only; it is not an ArangoDB store adapter and not the dropped milestone M5 ([`roadmap.md`](./roadmap.md)). Each parity test sends one of the 23 GraphQL queries of `binocular-frontend-new` to the old backend and to the new backend's Legacy mount, both over one copy of the indexed data, and compares the two answers ([`CONTEXT.md`](../../CONTEXT.md), entry "Parity test"). The oracle is the GitHub-only image `ghcr.io/inso-world/binocular-database:3.12.test-data`, whose recorded state lives in [`old-backend.md`](../research/old-backend.md); the new backend never connects to ArangoDB ([`vision.md`](./vision.md), constraint C4). The tests live in `app` behind the Maven profile `parity`, and run the old backend in a Testcontainer; `mvn verify` does not run them. The rules for the accepted differences live in the file that each domain-area doc names in its section "Deviations from the Legacy backend".
- Decision (Product Owner, 2026-12-02): the Playwright tests of the second condition of constraint C4 run in the repository `binocular-frontend-new` with a pinned Playwright version ([`vision.md`](./vision.md), constraint C4); C4 owns their pass condition. The Parity test of the backend compares the GraphQL answers of the old backend and of the Legacy mount; nothing compares rendered pixels.

## Architecture rules

Module boundaries are enforced by Maven dependencies, plus Maven Enforcer and ArchUnit rules (see ADR 0001). The ArchUnit rules are `ArchitectureRules` in the tests of `app`; `ArchitectureRulesTest` proves each rule against a fixture that breaks the rule. Do not restate the rules in prose; change the build and the rule changes with it.

## Documentation freshness

- A pull request that changes a module or a port also updates the matching diagram in `docs/architecture/` and in the `README.md` of the module.
- CI is the authority. Decision (Product Owner, 2026-12-01): the GitHub workflow [`docs.yml`](../../.github/workflows/docs.yml) runs the script [`check_docs.py`](../../.agents/skills/write-docs/check_docs.py) on each pull request and fails when the script reports an error. The script checks that each relative link resolves, that every Mermaid block parses, that a node of the diagram in [`modules.md`](../architecture/modules.md) names each module without submodules, that each module has a `README.md`, an `AGENTS.md`, a `CONTEXT.md` and a `CLAUDE.md`, that the second line of each module `AGENTS.md` is the import `@README.md`, that each `CLAUDE.md` contains only the import `@AGENTS.md`, and that no `GLOSSARY.md` exists. A warning of the script does not fail `docs.yml`. The script warns about a Mermaid block that it cannot check; `docs.yml` runs the script with the option `--strict`, which makes the warning an error.
- A committed Stop hook for Claude Code is a convenience. It never replaces CI.

## Drift between the docs and the code

Decision (Product Owner, 2026-11-22). In this section, "the docs" are the files that the ownership table of the root `AGENTS.md` names, every module `README.md`, every module `AGENTS.md` and every module `CONTEXT.md`. The files in `docs/research/` are dated research records and are not docs in this sense. Each module `AGENTS.md` names, in its section "Docs", the docs that govern the code of the module. The `README.md` of the module governs the code of the module as well.

1. The code agrees with the docs. No contributor and no agent writes code that disagrees with the docs.
2. When a task needs code that the docs do not allow, the agent stops before the agent writes the code and asks the human who gave the task. The human decides the change of the doc first; the changed doc and the code then land in the same pull request.
3. Drift is any disagreement between the docs and the code that exists on a branch, whoever finds the disagreement. Drift is a major bug. Drift has three forms:
   - The code does what a doc rules out, or does not do what a doc requires.
   - The code decides a question that a doc marks "Undecided:".
   - The code depends on a module or a port in a way that [`modules.md`](../architecture/modules.md) or [`ports.md`](../architecture/ports.md) does not show.
4. An agent that finds drift fixes nothing: the agent changes neither the doc nor the code to make the two agree, and does not write code around the drift. The agent stops the part of its task that depends on the drifting rule, may finish the parts that do not depend on the drifting rule, and writes a drift report with the fields of the table below.
5. A judge decides which side is wrong and why: the human in the loop, or an LLM judge. An LLM judge is a second agent session that did not work on the task and that receives only the drift report and the files that the drift report names, for example a fresh subagent in Claude Code. The verdict is one of four: the doc is wrong, the code is wrong, both are wrong, or the judge cannot tell. The human in the loop reads every verdict of an LLM judge before anyone acts on the verdict, and decides every case in which the judge cannot tell.
6. When the doc is wrong, the human in the loop takes the drift report to the team, and the team reconciles the doc: the Product Owner decides when the doc holds a decision of the Product Owner, and an ADR changes only by an amendment. Nobody changes the doc before the team agrees on the new text.
7. When the code is wrong, the human in the loop decides how the code is fixed. An agent fixes the code only on the explicit instruction of the human in the loop, in a pull request that links the drift report.
8. When both are wrong, step 6 settles the doc first, and step 7 then fixes the code against the reconciled doc.
9. The human in the loop records each drift as an issue of the type bug with the severity major. Undecided: the label or the field that marks the severity major; the setup of the forge in kickoff Phase 5 ([`kickoff.md`](./kickoff.md)) settles the label or the field.

The fields of a drift report. Example, with invented paths, because no code exists on 2026-11-22:

| Field | Content | Example |
|---|---|---|
| The doc | The file, the section and the quoted sentence | [`vcs.md`](../architecture/domains/vcs.md), section "Ref and Reachable Commit", point 2: "A full Indexing Run records no "no longer present" Fact for a Commit." |
| The code | The file and the line, and what the code does | `core/src/main/kotlin/at/ac/inso/busy/binocular/core/recording/application/usecase/CloseFullRun.kt:42` appends `present, no` for each Commit that the walk of the Indexing Run did not read. |
| Evidence | The test or the command, and the output that shows what the code does | `mvn -pl core test -Dtest=CloseFullRunTest`: the test `closesForcePushedCommit` expects `present, no` for the Commit `abc123`. |
| History | The last commit that changed the quoted sentence and the last commit that changed the code, from `git log -L` or `git blame` | The sentence: `d4e5f6a` of 2026-11-22; the code: `a1b2c3d` of 2027-01-10. |
| Impact | What goes wrong for a user, or for a later change, while the drift stays | The Legacy mount stops serving `abc123` after a force-push, although `abc123` stays a Commit of the Project. |
| Guess of the agent | Which side the agent thinks is wrong and why, marked as a guess | Guess: the code is wrong, because invariant 11 of [`recording.md`](../architecture/domains/recording.md) says the same as the quoted sentence. |

## Versioning and releases

- SemVer, staying on 0.x until the GraphQL contract and the portable database schema stabilise.
- The portable database schema has its own schema-version number, separate from the application version.
- Release automation is out of scope until the first vertical slice works. Until then only snapshot builds exist.

## Contributions

MIT licence. Contributions come in under the same licence. There is no CLA and no DCO until outside contributors appear.

## How to write an issue

Proposal (2026-12-01): the author writes an issue for a reader who knows the project and does not know the task. The issue says why the work exists and when the work is done. The developer decides how to do the work.

```markdown
# <emoji> <Verb> <object>

<Why: one to three sentences. What is missing, and who needs it?>

## Done when

- [ ] <A result that a person can see or test>

## Not included

- <Work that a reader would expect in the issue>

## Start here

- <At most three links: a doc section, an example, a class>
```

The sections "Not included" and "Start here" are optional. An issue holds no empty section and no section that says only "None".

The title starts with one gitmoji: a Unicode emoji for the kind of the issue, then a space. The commit format does not use the gitmoji.

| Emoji | Use it when the issue |
|---|---|
| ✨ | adds a feature |
| 🐛 | fixes a bug |
| 📖 | writes or changes a doc |
| ✅ | adds or changes tests |
| ♻️ | refactors code without changing behaviour |
| 🎨 | improves format or style without changing behaviour |
| 🔥 | removes code or docs |
| 🚀 | improves performance |
| 🔒 | fixes a security problem |
| 💥 | changes behaviour in a way that breaks existing users |
| 🏗️ | changes the build or the architecture |
| 👷 | changes CI or its workflows |
| 🔧 | changes config or tooling |
| 🎉 | creates a release |

An epic uses ✨ when no other emoji fits its goal.

1. An issue has one result.
2. The text explains the purpose in plain words before the text names a document, a rule number or an issue.
3. The text has 60 to 150 words, without the title, the headings and the Markdown marks. A decision with a table has at most 200 words. The author splits a longer issue, or moves details to the doc that owns the details.
4. "Done when" has three to five points. Each point is one sentence about a result, and is an acceptance criterion. A decision may have fewer points.
5. An acceptance criterion names a class or a method only when other code or a doc already names the class or the method.
6. The proof of an acceptance criterion is a test, or the diff when the criterion is about a doc. The issue names only a different proof, such as a benchmark.
7. A rule of the domain stays in the doc that owns the rule, and the issue links to the doc. An issue keeps a detail that no doc holds when a wrong guess would be expensive, for example when v1.0 freezes the result.
8. The fields of GitHub hold the parent, the blockers, the labels and the milestone. The text does not repeat the fields.
9. An issue of a decision asks one question, and gives the recommended answer with one reason.
10. The text is Simplified Technical English, as the section "Human-facing files" of the skill [`write-docs`](../../.agents/skills/write-docs/SKILL.md) says.
11. The title uses the Unicode emoji, not the shortcode (`✨`, not `:sparkles:`).

The issue of an epic holds the title, the goal in one to three sentences and "Done when".

## Definition of ready

Proposal (2026-11-26): an issue of a feature is ready for implementation when the issue meets every row of the table below. A feature is a change to what Binocular reads, stores or answers. The skill [`refine-issue`](../../.agents/skills/refine-issue/SKILL.md) checks the rows.

| Id | A ready issue |
|---|---|
| R1 | follows the section "How to write an issue", and uses the terms of [`CONTEXT.md`](../../CONTEXT.md). |
| R2 | belongs to one primary domain area, found with the decision tree of [`domains/README.md`](../architecture/domains/README.md). The issue states what the issue leaves out when a reader would expect the work. |
| R3 | depends on no question that a doc marks "Undecided:". |
| R4 | has, for each piece of data that the feature takes from a Provider, a real answer of the Provider that contains the data, with the endpoint or the command and the date of the answer. The answer is a test fixture in the repository or a comment on the issue. A feature that takes no data from a Provider meets R4. |
| R5 | has the milestone of its release of [`roadmap.md`](./roadmap.md). |
| R6 | has one sub-issue for each pull request when the feature needs more than one pull request. The parent issue holds the acceptance criteria of the feature, and each sub-issue holds the acceptance criteria of one pull request. [`domains/README.md`](../architecture/domains/README.md), section "Changes across domain areas", says when a change is split. |

## Definition of done

Each pull request meets the layers of the table below. Each layer is a subsection of the section "Definition of done".

| Pull request | Layers that apply |
|---|---|
| Every pull request, a bug fix and a change of the docs included | "Every pull request" |
| A pull request of a feature that does not close the issue of the feature | "Every pull request" |
| The pull request that closes the issue of a feature | "Every pull request" and "Every feature" |
| The pull request that closes the issue of a feature that changes a module in `indexer/` | "Every pull request", "Every feature" and "Indexer features" |
| The pull request that closes the issue of a feature that adds a Provider module in `indexer/` | "Every pull request", "Every feature", "Indexer features" and "A new Provider" |

The points P1 to P5 are in force. Proposal (2026-11-26): every further point of a layer, and each rule of the list below, binds no contributor until the team accepts the point or the rule. The skills [`implement-feature`](../../.agents/skills/implement-feature/SKILL.md) and [`complete-ticket`](../../.agents/skills/complete-ticket/SKILL.md) apply each proposed point and label the point "Proposal". A contributor may skip a proposed point and then names the skipped point in the pull request text.

- The pull request text states one status for each point of each layer that applies. The only statuses, in the pull request text and in the skills, are:
  - "met", with the proof;
  - "pending", when a review, CI or the reviewer of the pull request has not settled the point yet;
  - "not met", with what fails;
  - "does not apply", with the reason;
  - "waived", with the name of the human who waived the point.
- Only a human waives a point, and only a point that CI does not check. An agent waives no point. Nobody waives a failing CI check.
- A point that needs a tool that does not exist yet names the tool after "Planned, not built yet". The issue that builds the tool blocks the first feature that needs the tool.

### Every pull request

| Id | Status | Point |
|---|---|---|
| P1 | In force | Tests exist and `mvn verify` is green. |
| P2 | In force | The code agrees with the docs that the section "Docs" of the `AGENTS.md` of each touched module names; drift found on the way is reported as the section "Drift between the docs and the code" says, not fixed. |
| P3 | In force | Diagrams and any affected `CONTEXT.md` are updated, and there is an ADR if the change is hard to reverse, surprising and a real trade-off. |
| P4 | In force | The pull request title follows the commit format. |
| P5 | In force | CI is green, as the section "Workflow" requires. The checks of CI are listed in the section "Testing" and in the section "Commits and pull request titles". |
| P6 | Proposal | The branch disables no test, and each test of each module whose `src/` folder the branch changes ran and passed. Point P6 is not met when a test of a module whose `src/` folder the branch changes did not run, for example a Testcontainers test on a machine without a running Docker, or for a live test of point I2 that nobody ran. For a test that CI runs, the CI run is the proof. |
| P7 | Proposal | Each integration test that the branch adds or changes passed the integration test review. |
| P8 | Proposal | No log statement that the branch adds or changes writes personal data or an access token. No test fixture that the branch adds or changes holds personal data or an access token: a recorded answer of a Provider in a test fixture holds a replacement for each name, email address and access token of the answer. |

### Integration test review

Proposal (2026-11-26): an integration test is a `*IT` class or a contract suite of `core-testkit`. Before the author opens the pull request, three reviewers check, in parallel, each integration test that the branch adds or changes. Each reviewer is an agent with a fresh context. A reviewer receives the issue, the docs, the code and the tests, and receives no conversation of the author. A contributor who works without an agent asks the reviewer of the pull request to do the three checks.

| Reviewer | Looks for |
|---|---|
| Critical software engineer | A bug in the code. A failure case without a test, for example a process that dies in the middle of a batch, a rate limit, a Cancellation or a second Indexing Run. A test that passes while the code is broken. |
| Critical software architect | A dependency or a class on the wrong side of a module boundary. A flaw in the design of a port. A test in the wrong module, for example a case that belongs in a shared contract suite and sits in one adapter. A rule or a table row of the domain area doc without a test. |
| Input data | An input without a test: an empty value, a missing field, a deleted user, an answer of more than one page. For an indexer, the reviewer also compares the tests with the recorded answers of the Provider. |

1. Each finding of a reviewer becomes a test, unless a human rejects the finding with a reason.
2. A new test that fails shows a bug. The author fixes the bug before point P7 is met.
3. The three reviewers check, one more time, the tests that steps 1 and 2 added or changed. Each finding that is still open after the second check goes to the human who gave the task.

### Every feature

Proposal (2026-11-26):

| Id | Point |
|---|---|
| F1 | Each acceptance criterion of the issue has a proof that passes, and the reviewer of the pull request accepts each acceptance criterion. |
| F2 | For a feature that adds data: `cli index` stores the data, a read port returns the data, and a test in `app` proves both. The feature needs a query only when the issue names the query. |
| F3 | When the feature changes what happens to a store that already holds data, one acceptance criterion states the effect: the next full Indexing Run adds the new data, the Operator needs a Reset, or the stored entities stay without the new data. A change of the database schema has a test that upgrades a SQLite file of the previous schema version. |
| F4 | When one of the 23 queries of `binocular-frontend-new` serves data that the feature changes, the Parity test of the query passes, and the section "Deviations from the Legacy backend" of the domain area doc lists each accepted difference that the feature adds. Planned, not built yet: the parity harness of step R1 of [`roadmap.md`](./roadmap.md). |
| F5 | A person who did not write the feature can use the feature with the docs alone. An agent with a fresh context that reads only the docs tries the feature and reports each missing or wrong step. |

### Indexer features

Proposal (2026-11-26):

| Id | Point |
|---|---|
| I1 | When GitHub and GitLab both offer the data, `indexer/github` and `indexer/gitlab` both read the data and pass the shared contract suite. When one Provider does not offer the data, the `CONTEXT.md` of the indexer of that Provider says so. An issue that covers one of the two Providers on purpose says so and links a follow-up issue for the second Provider before the issue closes. |
| I2 | Each test fixture of a Provider is a recorded answer of the real Provider, with the endpoint or the command and the date. A recorded answer freezes the Provider data at its capture date; when the Provider changes afterwards, such as a deleted user, an edited item body, or an archived repository the Provider now serves as current, a new recording yields different data, and the stored fixture, not the live Provider, is the truth of the test (recorded 2026-12-02, review of pull request 33); the parity image and the archived GitHub repository of constraint C4 stay frozen, so the drift is bounded to test fixtures. Point P8 governs the personal data and the access tokens in the test fixture. The author runs the live test, which calls the real Provider and runs only with a Maven profile, once against the test repository of the team, and states the result in the pull request. CI calls no live Provider. Planned, not built yet: a test repository on GitHub and a test project on GitLab, with content that test accounts create. Each author uses an access token of the author. |
| I3 | Each case of the list "Indexer cases" has a test, or the pull request gives the case the status "does not apply" with the reason. When a later release brings the case, the reason names the release of [`roadmap.md`](./roadmap.md). |
| I4 | Each Provider attribute that the feature maps to a Canonical attribute for the first time appears in the table of [`domain-model.md`](../architecture/domain-model.md), section "Entities at a glance". The column "Identifying attributes" names each new Canonical attribute that points at a person. |
| I5 | The pull request states how many requests to the Provider the feature adds for each item, and how long one Indexing Run of the test repository takes. No limit applies until the team sets the quality goals of kickoff item D4 ([`kickoff.md`](./kickoff.md)). |
| I6 | The docs name each permission of the access token that the feature needs and hold a configuration example, and the page `facts-by-example.md` of the indexer shows the new data. |

Indexer cases of point I3:

- A second Indexing Run over unchanged data.
- An answer of the Provider that spans more than one page.
- A rate limit, a rejected access token or an outage of the Provider in the middle of an Indexing Run.
- A Cancellation.
- An item that the Provider deleted.
- An item that the indexer skips, with the entry in the Run summary and the item counts.
- A resume from a Checkpoint.
- The cut of the Index window.

### A new Provider

Proposal (2026-11-26):

| Id | Point |
|---|---|
| N1 | The feature has one sub-issue for each port that the new indexer implements, and each port passes the contract suite of the port, the connection test of a Source port included. An indexer of an ITS Source also implements `MentionFinder`. |
| N2 | The module has a `README.md`, an `AGENTS.md`, a `CLAUDE.md` and a `CONTEXT.md`. The unit matrix of [`ci.yml`](../../.github/workflows/ci.yml) lists the module. [`modules.md`](../architecture/modules.md), [`ports.md`](../architecture/ports.md) and [`where-does-my-change-go.md`](../architecture/where-does-my-change-go.md) show the module. The module has a page `docs/facts-by-example.md`. `app` wires the module. The module holds its config classes and its metadata file ([`implementation/README.md`](../architecture/implementation/README.md), section "Configuration properties"). The enum `Provider` of `core` lists the Provider ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "Provider list"). |
