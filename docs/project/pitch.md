# Pitch for MB

Draft of 2026-11-19, written for MB, the head of BUSY, who decides the vision. This file owns no decision. The decisions are in [`vision.md`](./vision.md), [`roadmap.md`](./roadmap.md) and [`stakeholders.md`](./stakeholders.md); each statement below is a proposal until MB accepts it. The text avoids the project terms of [`CONTEXT.md`](../../CONTEXT.md) so that MB can read the text without the glossary.

## Binocular: one overview of where a software project stands

**The problem.** To know where a project stands, a technical lead or a project manager opens the ticket system, the version control system and the CI system, and joins the results by hand. The questions are always the same. What was committed? Which pipelines are running, and is the build red? Are there merge conflicts? Did the tests get slower? What comes next? The team of JG, a BUSY colleague and technical lead of a software project, does this every day.

**The idea.** Binocular gathers the data of these systems in one place and links the data: commit, merge request, ticket, pipeline. Binocular works out each answer once. People see the same answers in the IDE, on a web page and in the AI assistant that they already use.

**What JG sees.** The numbers below are invented.

```
Project X                          updated 2 min ago   [Refresh]
NOW      3 pipelines running · 1 failed (main, 4 min ago)
CHANGED  12 commits since yesterday · 3 open merge requests
RISK     MR !214: quality gate failed, conflicts in 4 files
TREND    pipeline duration +18 % over 4 weeks · 2 flaky tests
NEXT     7 tickets due this sprint · 2 blocked
```

**Why not just ask an AI assistant that has GitHub or GitLab access?** Such an assistant reads one system at a time, as the system is right now. Binocular adds history (is the test suite getting slower?), links across systems (customer ticket, internal ticket, merge request, build) and the same answer for every person. No measurement exists yet that shows whether Binocular saves effort or cost. The Product Owner tests the claim on five real questions ([`vision.md`](./vision.md), section "Alternatives considered").

**The path.**

1. The new backend replaces the old backend and reproduces everything that the current frontend reads. The tutors lose nothing, BUSY can retire the old backend, and every later step builds on one base.
2. The overview for the team of JG: the current state, the risk of merge requests, conflicts and pipeline trends. The overview appears in the IDE, on the web and in the AI assistant.
3. Later: code quality (Sonar), Jira next to GitLab, flaky tests and a view for project managers.

**Success.** The team of JG uses Binocular on every working day instead of the three systems.

**What the Product Owner needs from MB.**

- MB agrees that the overview for technical leads and project managers is the main goal, next to the use by tutors.
- MB names the person who builds the web application and the IDE part.
- MB approves a pilot with the team of JG.

**Risks.**

- The team is small.
- The setup with an internal tracker and a customer tracker rests on one project.
- No measured saving exists yet.
- Step 1 shows nothing new to users.
