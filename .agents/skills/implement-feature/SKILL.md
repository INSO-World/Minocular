---
name: implement-feature
description: >
  Builds a feature from a GitHub issue against the definition of done. A feature is a change to
  what Binocular reads, stores or answers, such as a new indexer or new data in an indexer.
  Trigger before the first edit of code or docs for a feature, again before you report a
  feature as done, and on "/implement-feature" or "implement issue #N".
---

# Implement Feature

The points, their ids, the layers and the statuses live in
[`engineering-practices.md`](../../../docs/project/engineering-practices.md), from the section
"Definition of ready" to the end of the file. Read those sections at the start of every run;
this skill restates no point.

Called again before "done" with the earlier steps complete: go to Step 6.

## Step 1: Load the issue

```bash
gh issue view <id> --comments
gh issue view <id> --json parent,subIssues,blockedBy
```

With no issue id, ask for one. Read the parent issue when there is one. When the issue has
sub-issues, build one sub-issue per branch: ask which one.

Done when you hold the issue, its comments, its parent, its sub-issues and its blockers.

## Step 2: Check that the issue is ready

Walk every row of "Definition of ready". When a row fails, or a blocker is open, stop before
any edit: list what fails and offer `refine-issue`.

Done when each row is met, or the user told you to skip it.

## Step 3: List the points that apply

Pick the layers with the layer table. Decide whether this pull request closes the feature as
Step 3 of [`complete-ticket`](../complete-ticket/SKILL.md) says. Print one line per point of
each layer: id, "applies" or "does not apply" with the reason, and "Proposal" where the
point is one. For a point that names a tool as "Planned, not built yet", find the issue that
builds the tool; while that issue is open, stop and tell the user that it blocks the feature.

The layers of a later pull request shape the design now: list them for the whole feature too.

Done when every point of every layer of the feature is listed.

## Step 4: Branch

```bash
gh repo view --json url -q .url
git remote -v
```

`<remote>` is the remote whose URL points at that GitHub repository, whatever its name.

```bash
git fetch <remote> develop
git switch -c feature/<issue id> <remote>/develop
```

`<issue id>` is the id of the sub-issue when there is one. Use `fix/` instead of `feature/` for a bug,
and `docs/` for a change of docs only. Keep the current branch when its
name already holds that id. With uncommitted changes of other work, ask first.

Done when you are on a branch whose name holds the issue id.

## Step 5: Build

Read the `README.md` of each module you will touch and the docs its `AGENTS.md` lists under
"Docs". Then, for each acceptance criterion, in this order:

1. Change the doc. A change that the docs do not allow needs the human's decision first (root
   `AGENTS.md`, "The code agrees with the docs").
2. Write the test that is the proof of the criterion, and see it fail.
3. Write code until the test passes.

Run tests as Step 4 of [`complete-ticket`](../complete-ticket/SKILL.md) says.

Done when every acceptance criterion of the issue has a passing proof.

## Step 6: Prove

Print a table with one row per point from Step 3: id, status, and the proof or the reason.
A proof is a test name, a command with its output, or a file and section. Use only the
statuses of the section "Definition of done"; a point that `complete-ticket` or CI settles is
"pending".

While a point is pending or not met, report the work as ready for `/complete-ticket`, name
those points, and keep the word "done" for later.

Done when every point from Step 3 has a status backed by evidence from this session.
