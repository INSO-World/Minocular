---
name: review-branch
description: >
  Reviews the current branch against `develop` with reviewer agents that have not seen the work,
  lets fresh verifier agents check every finding, and reports the findings: bugs, drift between the code and the docs, changes that the diff
  misses, performance, glossary terms in code, the points of the definition of done, the tests,
  doc rules without a test, code that exists but does nothing that the branch needs, and the
  rules of the root `AGENTS.md`. Report only: changes no file, commits nothing and posts nothing
  on GitHub.

  Trigger on "/review-branch", "review my branch", "review the branch against develop",
  "review my changes", "what is wrong with this branch", or any request to check the work of
  the current branch before or after its pull request is open, even without the word "review".
---

# Review Branch

Review the work of the current branch against `develop` and report what you find. The author
decides what happens to each finding.

**Report only.** This skill reads and reports. It changes no file of the repository, stages,
commits and pushes nothing, and switches no branch. It posts nothing on GitHub: no review, no
comment, no reply to a review comment, no label. A post notifies people and stays public, and
the drift procedure lets no agent fix drift on its own. Only an explicit instruction of the user
in this session that names what to post and where allows a post, and then only that post.
Read-only commands are allowed: `git log`, `git diff`, `git fetch`, an existing test, the doc
checks.

The rules that the review applies live in the docs; this skill names where they are and
restates none. The skill [`complete-ticket`](../complete-ticket/SKILL.md) runs this skill as its
Step 5a, before the commit. On its own, this skill reviews at any time: after new commits on an
open pull request, or on the branch of a teammate that the user has checked out.

## How the review runs

The session that runs this skill is the lead. The lead finds the branch and the facts (Steps 1
and 2), starts the reviewers (Step 3), applies the lenses of group D itself (Step 4), merges all
findings (Step 5), lets verifiers check every finding (Step 6), and writes one report (Step 7).
A reviewer is a fresh agent that follows the section "Reviewer instructions" for its group of
lenses. A verifier is a fresh agent that follows the section "Verifier instructions".

| Group | Lenses ([`lenses.md`](lenses.md)) | Applied by |
|---|---|---|
| A: Code | Correctness, Performance, Simplicity, Code without a use | a reviewer |
| B: Docs | Drift, Rules that only a reviewer checks, Glossary terms in code, Docs | a reviewer |
| C: Completeness and tests | Scope, Changes missing outside the diff, Tests, Doc rules without a test | a reviewer |
| D: Mechanical | Commits and title, Secrets and personal data, Doc checks, Merge | the lead |

A reviewer has not seen the work, so it has no reason to defend the work, and each group gets
the full attention of one agent. The lead may have written the code, so the lead applies only
the lenses of group D and drops no finding of a reviewer.

## Step 1: Find the branch and its base

```bash
git remote -v
git rev-parse --abbrev-ref HEAD
git status --short
```

`<remote>` is the remote whose URL points at the GitHub repository of Binocular, whatever its
name. When two remotes point at GitHub, ask which one. `<owner>/<repo>` is the path of that URL.

```bash
git fetch <remote> develop
```

`git fetch` updates only the remote-tracking branch; the working tree stays as it is.

- On `develop` or `main`, or with no commit ahead of `<remote>/develop` and a clean working
  tree: tell the user that there is nothing to review, and stop.
- With uncommitted or untracked changes: the review covers them too.

Take the issue id from the branch name when one segment is a number (`feature/19` → `19`).
Otherwise ask the user. A change with no issue uses `#0`.

Done when you hold the branch, `<remote>`, and the issue id or `#0`.

## Step 2: Load the facts

```bash
git log --format='%h %s' <remote>/develop..HEAD
git diff --shortstat <remote>/develop...HEAD
git diff --shortstat HEAD
git ls-files --others --exclude-standard
```

The changed lines are the insertions and the deletions of both `--shortstat` lines, plus the
lines of the untracked files.

The issue: `gh issue view <id> --comments` and `gh issue view <id> --json parent,subIssues`.
Without `gh`, read the public API: `curl -s https://api.github.com/repos/<owner>/<repo>/issues/<id>`
and the same URL with `/comments`. When a clone of the GitHub wiki of the repository sits beside
the repository (for example `../Minocular.wiki`, the folder that `git clone` of the wiki
creates), the entry of the issue there shows which scope belongs to a neighbouring issue:
`Home.md` indexes the epics, and each epic file lists its issues.

The open pull request of the branch, when one exists: `gh pr view --json number,title,body,url,reviews`
and `gh api repos/<owner>/<repo>/pulls/<n>/comments`. Without `gh`:
`curl -s "https://api.github.com/repos/<owner>/<repo>/pulls?head=<owner>:<branch>&state=open"`,
then `/pulls/<n>/reviews` and `/pulls/<n>/comments`. Answer none of the review comments.

The CI result of the head commit, when the head commit is pushed: `gh pr checks <n>`, or without
`gh`: `curl -s https://api.github.com/repos/<owner>/<repo>/commits/<sha>/check-runs`. A green CI
run of the head commit is the proof of the points P1, P5 and P6; a commit that is not pushed,
and an uncommitted change, have no CI run.

On Windows, read each answer of the API as UTF-8, because titles and comments can hold emoji:
save the answer to a temporary file and read the file, or print the answer with Python after
`sys.stdout.reconfigure(encoding="utf-8")`.

Done when you hold the commits, the number of changed lines, the issue or `#0`, the pull
request and its review comments or the fact that there is none, and the CI result of the head
commit or the fact that it has none.

## Step 3: Start the reviewers

Take the first way that fits:

1. You can start agents (in Claude Code, the `Agent` tool), and the branch changes more than
   200 lines: start three reviewers, one for each of the groups A, B and C, in one message, in
   parallel (`subagent_type: "general-purpose"`).
2. You can start agents, and the branch changes at most 200 lines: start one reviewer for the
   groups A, B and C together. Three agents would each read the same small diff.
3. You cannot start agents, because your tool has none or this session is itself an agent:
   after Step 4, follow the section "Reviewer instructions" yourself for the groups A, B and C,
   and write under "Not checked" that the lead applied every lens.

The prompt of each reviewer:

```
You are a reviewer of the branch <branch> of the repository <absolute path of the repository>,
against <remote>/develop, with the uncommitted and untracked changes. Read
.agents/skills/review-branch/SKILL.md and follow its section "Reviewer instructions" for
<the group A | the group B | the group C | the groups A, B and C>. The issue is <#id | #0>.
<The pull request is #n. | There is no pull request.> Change nothing and post nothing.
```

Send the prompt and nothing more: no summary of this session and no view of the code, so that
the reviewer forms its own. Keep the id of each reviewer: Step 6 may send it a question about
one of its rows.

Done when each reviewer has started, or when way 3 applies.

## Step 4: Apply group D

While the reviewers work, apply the lenses of group D ([`lenses.md`](lenses.md)). Check each
finding as step 4 of the section "Reviewer instructions" says, and write each finding as step 6
of that section says.

Done when each lens of group D has a finding or a note that it found nothing.

## Step 5: Merge the findings

When every reviewer has returned:

1. Put each row of each reviewer and of group D into one table, and number the rows. When two
   rows name one problem at one place, keep one row with the higher severity and both lenses.
   Note for each row the reviewer that wrote it, or the lead for group D; Step 6 needs the note,
   and the report does not show it.
2. Drop no row and lower no severity: the reviewers saw the code fresh, and the lead may have
   written the code. When the lead doubts a row, the row stays and ends with
   "Doubt of the lead: <reason>."
3. Name each reviewer that failed or returned nothing, with its lenses, under "Not checked".
4. List each review comment of the pull request that no row names under "Not checked", with
   its author and its `file:line`.

Done when one table holds every row of every reviewer and of group D.

## Step 6: Verify every finding

A reviewer checks its own findings, but it also wrote them. A verifier did not, so it tries to
refute each finding before the report shows the finding. Every row is verified, the rows of
group D and the NOTE rows included.

Take the first way that fits:

1. You can start agents: split the rows into batches of at most 10 rows, keep each drift report
   with the row of its drift, and start one verifier for each batch, in one message, in
   parallel (`subagent_type: "general-purpose"`).
2. You cannot start agents: follow the section "Verifier instructions" yourself, and write
   under "Not checked" that the lead verified the findings.

The prompt of each verifier:

```
You are a verifier of findings of a review of the branch <branch> of the repository
<absolute path of the repository>, against <remote>/develop, with the uncommitted and
untracked changes. Read .agents/skills/review-branch/SKILL.md and follow its section
"Verifier instructions". The issue is <#id | #0>. <The pull request is #n. | There is no pull
request.> The CI result of the head commit: <each check and its conclusion | none, because the
head commit is not pushed>. Change nothing and post nothing. The findings:

<the rows of the batch, with their numbers and without the ending "Doubt of the lead", and the
drift reports of the batch>
```

Send the prompt and nothing more. Context that lives in the repository or on GitHub (the code,
its comments, the tests, the docs, the issue, the review comments, the CI result) reaches the
verifier, in the prompt or through its own reading, because the verifier can check that context.
Context that lives only in this session stays out: no summary of this session, no doubt of the
lead, no intent of the author that no file states, and no verdict of another verifier. The
verifier cannot check that context, and it pushes the verdict one way. Keep the id of each
verifier for the round below.

When a verifier returns NEEDS DETAIL for a row, the reviewer that wrote the row reports in more
detail, in one round:

1. Send the question of the verifier, word for word, to the reviewer that wrote the row (in
   Claude Code, `SendMessage` to the id of the reviewer). Send all questions for one reviewer in
   one message, and the messages to different reviewers in parallel. For a row that two
   reviewers wrote, ask both. For a row of group D, or when the lead applied the lenses (way 3
   of Step 3), the lead answers, only with what a file or a command shows.
2. Send the answer of the reviewer, word for word and without a comment of the lead, to the
   verifier that asked, and ask for its final verdict.
3. A second NEEDS DETAIL for the row, or a reviewer or a verifier that cannot be reached, leaves
   the row UNVERIFIED, with the open question.

Apply each final verdict to its row:

- CONFIRMED: the row stays, with the evidence of the verifier.
- UNVERIFIED: the row stays, with the check that would settle it.
- REFUTED: the row leaves the table "Findings" and goes to the table "Refuted findings", with the
  reason of the verifier. A refuted drift takes its drift report along.
- A severity that the verifier changed: the row takes the new severity and ends with
  "Severity was <old severity>: <reason of the verifier>."

A row of a verifier that failed or returned nothing stays with the verdict "not verified", and
the verifier goes under "Not checked".

Done when every row has a final verdict.

## Step 7: Report

1. Fill the table "Definition of done" from the rows that stay in the table "Findings", their
   drift reports and the CI result: one row for each point of each layer that applies, by the
   layer table of [`engineering-practices.md`](../../../docs/project/engineering-practices.md).
   Use only the statuses of the section "Definition of done". A point that only the gate, CI or
   the reviewer of the pull request settles is "pending". While a drift report waits for a
   judge, the code does not agree with the docs, so point P2 is "not met". A refuted finding
   changes no point.
2. Sort the rows of the table "Findings" by severity, BLOCKER first, and number them again.

Use this template:

```markdown
# Review of <branch> against <remote>/develop

<#id and title of the issue, or #0> · <n> commits · <n> lines changed · <#n and URL of the pull request, or "no pull request"> · reviewers: <three agents | one agent | the lead> · verifiers: <n agents | the lead>

<One sentence: what the branch does.>

## Findings

| # | Severity | Verdict | Lens | Where | Finding |
|---|---|---|---|---|---|
| 1 | BLOCKER | CONFIRMED | Correctness | `path/File.kt:42` | What is wrong, the failure (input or state → wrong result), the fix in words, and the evidence of the verifier. |

## Drift reports

<One table for each drift of the table "Findings", with the fields of engineering-practices.md, or "None".>

## Definition of done

| Point | Status | Evidence |
|---|---|---|

## Refuted findings

| Severity | Lens | Where | Finding | Why it does not hold |
|---|---|---|---|---|

<Or "None".>

## Not checked

<What the review did not cover, for example "the gate did not run".>

Changed nothing, posted nothing.
```

Then stop, or go back to the skill that runs this skill. The user decides what happens to each
finding; this skill fixes nothing and posts nothing.

Done when the user has the report.

## Reviewer instructions

Follow this section when the lead started you as a reviewer, or when you are the lead and way 3
of Step 3 applies. Apply only the lenses of your groups.

1. **Load what your lenses need.** The diff: `git diff <remote>/develop...HEAD`, `git diff HEAD`
   and the untracked files (`git ls-files --others --exclude-standard`). For the group C: the
   issue, its comments and its entry in the wiki, as Step 2 says. For each group: the
   `README.md` of each module that the diff touches (`core`, `core-testkit`, `indexer/*`,
   `infrastructure/*`, `driving/*`, `app`), the docs that the section "Docs" of its
   `AGENTS.md` names, and its `CONTEXT.md`; the root `AGENTS.md` and the root `CONTEXT.md`; in
   [`engineering-practices.md`](../../../docs/project/engineering-practices.md) the sections
   "Testing", "Drift between the docs and the code", "Definition of done" and the layers after
   it. When a pull request exists, its review comments, as Step 2 says.
2. **Read** each changed file in full around each change, not only the hunks: a bug often sits
   where a changed line meets an unchanged caller.
3. **Apply** each lens of your groups. Read the lenses in [`lenses.md`](lenses.md), beside this
   file; each lens names the home of its rules.
4. **Check each finding** before you report it: read the code around it again, follow the
   callers, and look for a line that already handles the case. A finding that stays uncertain
   is reported as "unverified", with the check that would settle it, or dropped. Fewer findings
   that hold help the author more than many that may not. Do not run the gate (`mvn verify`,
   PIT): `complete-ticket` and CI run it. You may run one existing test to confirm a finding:
   the run writes only build output under `target/`, which git ignores. When CI ran the test on
   the head commit, cite the CI result instead.
5. **Mark the review comments** of the pull request. A finding that a comment already made ends
   with "Raised by <login> in the pull request." A comment on a point of your lenses that does
   not hold gets a NOTE row that says why, with the same ending.
6. **Return** only these three parts:
   - The rows of the table "Findings" of Step 7: severity, lens, where, finding.
     - Severity: BLOCKER for a bug, a drift, or a point of the definition of done that is not
       met; SHOULD-FIX for likely wrong or risky, not blocking; NIT for simplification, naming
       or structure when the code works; NOTE for worth knowing, no action asked.
     - Where: `file:line` of the current code. A finding in uncommitted changes says
       "uncommitted".
     - Finding: what is wrong, the fix in words, and the evidence that a verifier can check.
       For a bug: the input or the state, and the `file:line` of each step to the wrong result.
       For a drift: the quoted doc sentence. For a missing test or code without a use: where you
       searched. For each finding: the test or the command that shows it, when one exists.
   - One drift report for each drift, with the fields of the table of `engineering-practices.md`,
     section "Drift between the docs and the code".
   - One line "Not checked:" with what you could not check.
7. **Answer a question of the lead.** After you returned, the lead may send you the question of
   a verifier about one of your rows. Answer only with facts that a verifier can check: a
   `file:line`, a quoted sentence, a test, a command and its output. Do not argue for the row.
   When the question shows that the row does not hold, say so.

Done when you have read every changed file, applied every lens of your groups, and returned.

## Verifier instructions

Follow this section when the lead started you as a verifier, or when you are the lead and way 2
of Step 6 applies. You did not write the findings, so try to refute each one before you accept
it. Accept as evidence only what a file of the repository, the issue, the pull request or the CI
result shows; a claim of a row is no evidence of itself.

1. **Load the evidence** of each row. Read more than the row names: the fact that refutes a row
   often sits in a file that the row does not name. Example: a row says that a check is
   redundant and names only the file of the check, but the test that fails without the check
   sits in another test class.
   - The diff, as step 1 of the section "Reviewer instructions" says.
   - The code at the place of the row, its callers, and each test that calls that code, not
     only the tests that the row names.
   - The docs that govern the module of the place: the `README.md` of the module, the docs that
     the section "Docs" of its `AGENTS.md` names, and its `CONTEXT.md`, not only the docs that
     the row names.
   - The lens of the row in [`lenses.md`](lenses.md), beside this file. The lens holds the rule
     that makes the code a finding; judge the row by that rule.
   - For a row of the lens Scope: the issue, its comments and its entry in the wiki, as Step 2
     says.
   - For a row that names a review comment of the pull request: the text of the comment, as
     Step 2 says.
   - For a row whose evidence is a CI run: the CI result in your prompt.
2. **Try to refute** each row, on the current code:
   - A bug: follow the stated input or state through the code, and look for a line that
     already handles the case.
   - A drift: find the quoted sentence in the doc, and check that the sentence is in force, not
     deprecated and not replaced by a later amendment, and that the code at the named line does
     what the report says. Do not decide which side is wrong; a judge decides that.
   - A missing test: search the tests for a test that already covers the case.
   - Code without a use, or a needed comment: look for the state in which the code acts, as the
     lens "Code without a use" says.
   - A finding of group D: run its command again.
   - Each row: the `file:line` points at the code that the row means, and the fix in words
     agrees with the docs.

   You may run one existing test for a row, as step 4 of the section "Reviewer instructions"
   says. Do not run the gate.
3. **Give a verdict** for each row:
   - CONFIRMED, with the evidence: a line, a test, or a command and its output.
   - UNVERIFIED, with the check that would settle the row.
   - REFUTED, with the line, the test or the doc sentence that shows that the row does not hold.
   - NEEDS DETAIL, with one question to the reviewer that wrote the row. Use it only when the
     evidence of step 1 cannot settle the row, and the row lacks a fact that its reviewer can
     name: the input or the state that leads to the failure, the `file:line` of a step to the
     wrong result, the quoted doc sentence, or the test that shows the finding. Ask for one fact,
     and never for a fact that you can find yourself.

   You may change the severity of a row, with a reason, by the severities of step 6 of the
   section "Reviewer instructions".
4. **Return** only one line for each row: its number, the verdict, the evidence, the reason or
   the question, and the new severity if you changed it.
5. **Give the final verdict** when the lead sends you the answer of a reviewer to your question:
   CONFIRMED, UNVERIFIED or REFUTED, as step 3 says. The answer points at evidence and is no
   evidence of itself: check each fact that it names.

Done when every row of your batch has a verdict, and every row with NEEDS DETAIL has a final
verdict after the answer of its reviewer.

