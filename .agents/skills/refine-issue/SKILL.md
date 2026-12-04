---
name: refine-issue
description: >
  Drafts a GitHub issue that meets the definition of ready: acceptance criteria with proofs,
  sub-issues and blockers, as files that a human enters on GitHub. Trigger on
  "/refine-issue", "refine issue #N", "refine ticket", "split issue", or when
  implement-feature finds an issue that is not ready.
---

# Refine Issue

The rows an issue must meet live in
[`engineering-practices.md`](../../../docs/project/engineering-practices.md), section
"Definition of ready", and the points the work will have to meet in "Definition of done" and
the sections after it. Read them first; this skill restates no row.

## Step 1: Load the issue

```bash
gh issue view <id> --comments
gh issue view <id> --json parent,subIssues,blockedBy
```

With no issue id, ask for one.

Done when you hold the body, the comments, the parent, the sub-issues and the blockers.

## Step 2: Place the issue

Walk the decision tree of [`domains/README.md`](../../../docs/architecture/domains/README.md)
and check [`where-does-my-change-go.md`](../../../docs/architecture/where-does-my-change-go.md).
Read the domain area docs, and the `README.md` and the "Docs" of the `AGENTS.md` of each
module that changes.

Done when you can name the primary domain area, every module that changes and every layer of
the definition of done that applies.

## Step 3: Find the facts

Look up every fact yourself:

- each "Undecided:" point in those docs that the work depends on;
- each behaviour the issue relies on, in the docs or the code;
- the Provider data: send a read-only request (`gh api` for GitHub, the REST API for GitLab,
  git commands for git) to the team's test repository or a public repository, and keep the
  endpoint or command, the date and the part of the answer that shows the data, with names,
  email addresses and tokens replaced;
- each tool that a point names as "Planned, not built yet" and the feature needs, with the
  issue that builds it.

Done when every row of the definition of ready is met, or is an open question for the user,
or is a blocker.

## Step 4: Ask

Ask the open questions in one numbered round, each with your recommended answer, and repeat
until none is open. The decisions are the user's. An "Undecided:" point is settled by a change
of the doc that holds it, so it stays a blocker until that change is merged.

Done when no question is open.

## Step 5: Draft

Draft each issue with these headings:

```
## Context
## Acceptance criteria
- [ ] <criterion in glossary terms>. Proof: <test, or command and expected output>
## Domain area and modules
## Out of scope
## Stored data
## Provider data
## Release
## Blocked by
```

Split into sub-issues as the definition of ready and the layer "A new Provider" say. Each
sub-issue reads on its own, and its pull request leaves `develop` green. Carry every statement
of the old body and its comments into the draft, or list it as removed.

Done when you have checked every row of the definition of ready against the draft.

## Step 6: Hand over

A human creates and edits the issues on GitHub
([`engineering-practices.md`](../../../docs/project/engineering-practices.md), section
"Workflow"), so your `gh` commands only read. Write one file for each issue,
`issue-drafts/<issue id or short name>.md` at the repository root, in English: the title as
the first line, then the body. Leave the files uncommitted.

Show the user the whole draft, the split, the removed statements and every row that fails. List
for each file:
- the existing issue that the file replaces, or "new issue";
- the parent of a sub-issue;
- the issues that block the issue.

Done when each draft file exists and the user has that list.

## Step 7: Check what the human entered

When the user says that the issues are on GitHub, run
`gh issue view <id> --json body,parent,subIssues,blockedBy` for each issue and compare the
result with the draft. Call an issue ready only when it meets every row; otherwise list the
differences, the rows that fail and the blockers.
