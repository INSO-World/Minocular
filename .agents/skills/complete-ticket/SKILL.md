---
name: complete-ticket
description: >
  Runs the local gate (Maven `verify`, PIT where it applies) and reviews by fresh agents
  (drift, integration tests, docs-only use), then commits and opens a draft pull request into
  `develop` with the proof of the definition of done. Stops before the pull request when the
  gate is red.

  Trigger when the user says "/complete-ticket", "complete ticket", "commit and PR",
  "open PR", or otherwise asks to wrap up and submit the current work.
---

# Complete Ticket

Check the work, commit it, open the pull request. The gate is **hard**: when a gate command
fails, stop, show the output and ask the user to fix it. The user decides on the findings of
the drift review and the docs-only review; the findings of the integration test review follow
the definition of done.

This skill is fast feedback. CI and the reviewer of the pull request stay the authority
([`engineering-practices.md`](../../../docs/project/engineering-practices.md)). The rules
the review applies live in the docs; this skill names where they are and restates none.

## Step 1: Confirm the branch and the work

```bash
gh repo view --json url -q .url
git remote -v
```

`<remote>` is the remote whose URL points at that GitHub repository, whatever its name.

```bash
git status
git rev-parse --abbrev-ref HEAD
git fetch <remote> develop
```

- Working tree clean and no commits ahead of `<remote>/develop`: tell the user, stop.
- On `develop` or `main`: stop and ask for a branch name, then `git switch -c <branch>`.
  Every change reaches `develop` through a pull request; `main` takes changes only from `develop`.

Done when you are on a feature branch with work to submit.

## Step 2: Find the issue id

Take the issue id from the branch name when one segment is a number (for example
`feat/42/checkpoint-types` → `42`). Otherwise ask the user. A change with no issue uses `#0`
(allowed cases: [`engineering-practices.md`](../../../docs/project/engineering-practices.md),
section "Commits and pull request titles"). Look up the parent of a sub-issue with
`gh issue view <id> --json parent`.

Done when you hold an issue id, with its parent id if it has one, or `0` confirmed by the user.

## Step 3: List what changed

```bash
git diff --name-only <remote>/develop...HEAD
git diff --name-only HEAD
git ls-files --others --exclude-standard
```

From the three lists, note:
- the touched modules (`core`, `core-testkit`, `indexer/*`, `infrastructure/*`, `driving/*`, `app`);
- whether `core/` or any `mapping` package changed (Step 4 runs PIT);
- whether a module, a port or a `pom.xml` dependency edge changed (Step 6 checks the diagrams);
- whether an integration test was added or changed (Step 5 reviews it);
- which layers of the definition of done apply, by the layer table of the section
  "Definition of done" of `engineering-practices.md` (Step 5 and Step 8);
- which issues this pull request closes (Step 8), by `engineering-practices.md`, section
  "Workflow": its own issue when the pull request completes the work of the issue, none for
  `#0`;
- whether this pull request closes a feature (Step 5 and Step 8). It does when the issue is a
  feature with no parent and no sub-issue left to build, or when the issue is a sub-issue and
  every sibling is closed or has a merged pull request into `develop` whose text holds
  `Closes #<sibling id>`; the pull request then closes the parent too. A human closes issues by
  hand, so a merged sibling can still be open. List the siblings with
  `gh issue view <parent id> --json subIssues`; for each open sibling, run
  `gh pr list --base develop --state merged --search "<sibling id> in:body" --json number,body`
  and check the body for the line `Closes #<sibling id>`. When unsure whether the pull request closes an issue, ask.

Done when every changed path belongs to a module, to `docs/`, `.agents/`, `.github/` or the
root, and each item above is answered.

## Step 4: Hard gate

Running tests: with the IDE connected over IntelliJ MCP, run Maven there
(`mcp__idea__get_run_configurations`, then the Maven run configuration whose goals hold
`verify`). Without the IDE or such a configuration, run the shell command:

```bash
./mvnw verify
```

It runs ktlint, Maven Enforcer, ArchUnit, the unit and integration tests and the coverage
minimums. A JUnit run of the IDE is feedback while you build, and passes no gate: it skips
ktlint, Enforcer and coverage. Testcontainers needs a running Docker either way. On a ktlint
failure, run `./mvnw spotless:apply` and run the gate again.

When `core/` or a `mapping` package changed, also run:

```bash
./mvnw org.pitest:pitest-maven:mutationCoverage
```

Done when the gate, and PIT where it applies, succeed. On any other failure, stop here.

## Step 5: Reviews by fresh agents

Start every review that applies in one message, in parallel (`Agent` tool,
`subagent_type: "general-purpose"`). A fresh agent has not seen the work, so send it the
prompt alone, without a summary of this session.

### 5a: Drift review (every pull request)

```
Review the branch against <remote>/develop for Binocular. Read the diff with
`git diff <remote>/develop...HEAD`, the uncommitted changes (`git diff HEAD`) and the new
files (`git ls-files --others --exclude-standard`).

For each touched module, read the docs that the section "Docs" of the module's AGENTS.md
names, and check the diff against them. Also check the diff against:
- the section "Definition of done" of docs/project/engineering-practices.md and the sections
  after it, for the layers <layers from Step 3>;
- the section "Testing" of the same file;
- the root AGENTS.md, table "Where things are owned": a meaning written into a second home
  is a finding.

Drift is defined in docs/project/engineering-practices.md, section "Drift between the docs
and the code". For each drift, write a drift report with the fields of the table in that
section. Fix nothing; you only report.

Also flag tests that pass whatever the application code does (they test Kotlin, Spring or
the mock, not Binocular), files that look like secrets, and new dependencies that are not at
the latest version without a one-line justification in a commit body.

Report a punch list, each finding with file:line:
- BLOCKER: drift, or a Definition of done item that is not met.
- SHOULD-FIX: likely wrong, not blocking.
- NOTE: worth knowing, no action asked.
Drift reports go below the list. At most 400 words plus the drift reports.
```

### 5b: Integration test review (when an integration test was added or changed)

One agent per reviewer in the table of the section "Integration test review" of
`engineering-practices.md`, each with this prompt:

```
You are the reviewer "<reviewer name>" for Binocular. Your task is your row of the table in
docs/project/engineering-practices.md, section "Integration test review". Be critical.

Read the issue (`gh issue view <id> --comments`), the diff (`git diff <remote>/develop...HEAD`,
`git diff HEAD`, `git ls-files --others --exclude-standard`), and the docs that the section
"Docs" of each touched module's AGENTS.md names. Check each added or changed integration test:
<files>. Read the code under test too.

Fix nothing. Report each finding with file:line and the test that would expose it.
```

### 5c: Docs-only review (when this pull request closes a feature)

```
You are new to Binocular. Read only the docs: README.md files, CONTEXT.md files and docs/.
Read no source code and no test. Use the feature "<title of the feature issue>" as the person
it is for would, running only commands that the docs name. Change nothing in the repository.
Report each step that is missing, wrong or ambiguous.
```

### Findings

Show each report to the user verbatim.

- 5a: with a BLOCKER, ask: fix first, or open the pull request anyway. A drift report goes to
  the user, who decides as the drift procedure says; you change neither the doc nor the code
  for it.
- 5b: follow the numbered steps of "Integration test review". After new or changed tests,
  run Step 4 again before the second check.
- 5c: fix each doc finding with the skill `write-docs`, unless the user rejects it.

Done when every finding has an outcome: a test, a fix, a rejection by the user with a reason,
or open and shown to the user.

## Step 6: Diagrams and glossary

When Step 3 found a changed module, port or dependency edge, the diff must also change the
matching file in `docs/architecture/` (`modules.md`, `ports.md` or the diagram of the
domain area). When the diff adds or renames a domain term, it must also change the
`CONTEXT.md` that owns the term.

Done when each such change has its doc change in the diff. When one is missing, stop and tell
the user which file.

## Step 7: Stage and commit

Stage the files of this change by name. Leave out build output, IDE files and untracked
folders that the change does not need (for example `.idea/`, `.run/`, `help/`,
`issue-drafts/`); when unsure
about a file, ask. Never stage a file that holds a secret; warn the user instead.

Commit message, checked by `.githooks/commit-msg`:

```
#<issue id> <type>(<scope>): <description>
```

- Type from the list in `engineering-practices.md`; scope is the main touched module, or
  left out when the change spans several.
- Imperative description, first line under 72 characters, a body when the why is not obvious.

Done when `git commit` succeeded and the hook accepted the message.

## Step 8: Push and open the pull request

```bash
git push -u <remote> HEAD
gh pr create --base develop --draft --title "<first line of the commit>" --body "<body>"
```

The body holds:
- one paragraph: what changed and why;
- `Closes #<id>` for each issue that Step 3 says the pull request closes;
- **Modules touched** and **Docs changed**, from Step 3 and Step 6;
- the gate results of Step 4 and the findings of Step 5 that stay open;
- **Definition of done**: one entry per point of every layer that applies, with the status and
  the proof as the section "Definition of done" says, read from `engineering-practices.md` at
  run time. A point with the status "pending" is an unchecked checkbox.

Done when `gh` printed the pull request URL.

## Step 9: Report

Print the pull request URL, one line on what was committed, and the issues that a human closes
by hand after the merge.
