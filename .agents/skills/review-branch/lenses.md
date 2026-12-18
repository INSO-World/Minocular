# Lenses of review-branch

The lenses that the skill [`review-branch`](SKILL.md) applies, by group. The section "How the
review runs" of `SKILL.md` assigns each group: a reviewer applies the groups that its prompt
names, the lead applies the group D, and a verifier judges each row by the lens of the row.
Each lens names the home of its rules.

## Group A: Code

- **Correctness.** A wrong result, a missed error path, a race, a leaked resource, a wrong
  boundary: an empty input, an answer of more than one page, a time zone, the truncation of an
  `Instant`. For each bug, write the failure: the input or the state, and the wrong result.
- **Performance.** Work that grows faster than the data needs: a port call, a query or a read of
  a whole list inside a loop, a search through a list where a map fits, a copy of a collection
  for each batch, a lock held during a slow call, a blocking call that keeps other Sources from
  reading ([ADR 0009](../../../docs/adr/0009-tech-stack.md), decision 5). Name the size at which
  the cost shows, for example 100 000 Commits of one Ref. SHOULD-FIX when the cost grows faster
  than the data or blocks other Sources, NOTE otherwise. A cost that a comment or a doc accepts on
  purpose is no finding.
- **Simplicity.** One name for two things, a structure that is harder than the task needs, test
  data that two test classes duplicate. The code works, so each one is a NIT.
- **Code without a use.** Code that exists but does nothing that the branch needs, in the main
  code and in the tests: a check or a condition that repeats an earlier one, a branch or a
  `catch` that no reachable state enters, a class, a parameter or a field that only adds a name,
  a function that only forwards, a private member or a test helper that nothing uses. Code that
  looks useless is often needed for a reason that the code does not show, so prove each
  candidate before you report it. Look for the state in which the code acts: what runs between
  the code and the earlier check (a port call, an append, another thread that can change the
  state), each caller, each value that reaches the code, and the test that fails without the
  code. Then report exactly one of these:
  - No reachable state lets the code act: NIT, remove the code, and say why no such state
    exists.
  - A state lets the code act, but no test covers the state: SHOULD-FIX of the lens Tests, with
    the missing test.
  - A state lets the code act and a test covers it, but a reader cannot see the state in the
    code: NIT, add a comment that names the state and the test. The code stays.

  Example: a `checkNotStopping()` call before each Walk of a Ref looks like a repeat of the check
  before the read of the Source. A Cancellation can arrive during the port call that lists the
  Refs, and during the append of the Checkpoint of the previous Ref, and a test covers the second
  case. So the finding is a comment, not a removal.

## Group B: Docs

- **Drift.** The code against the docs of step 1 of the section "Reviewer instructions" of [`SKILL.md`](SKILL.md), in the
  three forms of drift that `engineering-practices.md`, section "Drift between the docs and the
  code", lists. Write one drift report for each drift. Fix nothing; mark your view of the wrong
  side as "Guess:".
- **Rules that only a reviewer checks.** The last paragraph of
  [`core/README.md`](../../../core/README.md), section "Rules inside `core`", names the rules
  that no tool checks; check them on the changed code of `core`. Check the root `AGENTS.md`:
  "A setting has one path", "Diagrams move with the build", the table "Where things are owned"
  (a meaning written into a second home), "Dependency versions are latest-first" (a new or
  changed version in a `pom.xml` without a one-line justification in a commit body), and the
  files that each module ships.
- **Glossary terms in code.** The names of the classes, functions, parameters and fields that
  the branch adds or renames, and the words of their KDoc and comments, use the terms of the root
  `CONTEXT.md` and of the module `CONTEXT.md`, with one meaning each, and none of the words that
  a `CONTEXT.md` lists under `_Avoid_`. [`core/README.md`](../../../core/README.md), section
  "Not responsible for", keeps the words of a Provider out of `core`. A new domain term without
  an entry in the `CONTEXT.md` that owns it fails point P3. A wrong term is a SHOULD-FIX; a term
  that a doc rules out for the module is a drift.
- **Docs.** Each sentence that the diff adds or changes in a doc follows the skill
  [`write-docs`](../write-docs/SKILL.md): its rules, its STE rules for a human-facing file, and
  its rule of where a doc goes. The script of `write-docs` runs in group D.

## Group C: Completeness and tests

- **Scope.** Each acceptance criterion of the issue has code and a test that proves the
  criterion. The branch takes no scope of another issue. A change that no criterion needs is a
  finding.
- **Changes missing outside the diff.** For each changed signature, port, type, rule or setting,
  search the whole repository, not only the diff, for each place that must change with it: each
  caller and each implementation of a changed port or interface, the contract suite in
  `core-testkit` and the fakes of the tests, each `when` with an `else` branch over a sealed type
  that gained a case, the config class and the metadata file of a setting, and each doc and
  comment that cites a changed rule. For a fix, also search for the same mistake in other
  places. A place that keeps the old behaviour is a bug, or a drift with a drift report; name
  the place and the change that it must follow.
- **Tests.** `engineering-practices.md`, section "Testing". A test that passes whatever the code
  does. A failure case without a test: the table of the section "Integration test review" lists
  the cases to look for. A disabled test (point P6).
- **Doc rules without a test.** For each rule, invariant and table row of the domain area docs
  (`docs/architecture/domains/`, with the index of the invariants in `domain-model.md`) that the
  changed code carries, find the test that fails when the code breaks the rule. This is the check
  of the reviewer "Critical software architect" in `engineering-practices.md`, section
  "Integration test review", applied to every test. A rule of changed code without such a test is
  a SHOULD-FIX, with the test to write. A rule of unchanged code is outside the review.

## Group D: Mechanical, applied by the lead

- **Commits and title.** Each commit subject, and the title of the pull request, against
  `.githooks/commit-msg`, the single home of the format (point P4). The hook reads a file: write
  each subject to a temporary file outside the repository and run the hook on the file.
- **Secrets and personal data.** Point P8, and every file that looks like a secret.
- **Doc checks.** When the diff changes a doc, run
  `python3 .agents/skills/write-docs/check_docs.py` (`python` where `python3` does not exist; add
  `--skip-mermaid` when `mmdc` is missing and say so), and report each line that step 3 of
  `write-docs` names.
- **Merge.** `git merge-tree --write-tree <remote>/develop HEAD` reports conflicts and leaves the
  working tree as it is. A conflict is a NOTE.
