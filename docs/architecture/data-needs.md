# Data needs of the use cases

This file rolls up the column "Data the answer reads" and the column "Questions the answer must resolve" of the user goals in [`use-cases.md`](./use-cases.md). The result is the input of the data model (G1 in [`kickoff.md`](../project/kickoff.md)). The method is section 1.6 of [`use-case-elicitation.md`](../research/use-case-elicitation.md). The words are the glossary [`CONTEXT.md`](../../CONTEXT.md). The Providers are in [`provider-entity-catalog.md`](../research/provider-entity-catalog.md) and, for GitLab time tracking and Jira, in [`jira-and-gitlab-time-tracking.md`](../research/jira-and-gitlab-time-tracking.md).

Proposal: the Product Owner accepts this table as the list of what the data model must hold. Until then, each row is a draft of 2026-11-19, built from 23 use cases of which 13 are `Grilled` and 10 are `Proposed`.

## Verdicts

- **Covered:** `CONTEXT.md` defines the element, and a Provider supplies the element.
- **Term gap:** `CONTEXT.md` has no term for the element, or names it only as a Proposal.
- **Provider gap:** the entity catalog holds no Provider API that supplies the element, or marks the API UNVERIFIED.
- **Time gap:** a use case needs the history of the element, and the glossary defines only the Current state.
- **Derived value:** the use case needs a count, a share or a trend that `core` or a consumer computes from stored elements.

## Elements

| Element | Needed by | Status in `CONTEXT.md` | Status in the entity catalog | Verdict |
|---|---|---|---|---|
| Commit, with author Account, date, parent Commits and diff hunks per changed file | TL1 to TL6, SE1 to SE5, TU1, TU2, TU4, RE1, DE1 | Defined (Commit). "Changed file" is not a glossary term; the Blobs of each File change are Facts of the Commit, and `core` computes the diff hunks from the Blobs (constraint C12 of `vision.md`). | Core entity, not in the catalog. | Covered. Decision (Product Owner, 2026-11-20): the term is File change, and a File is an entity ([`vcs.md`](./domains/vcs.md), section "Commit, File, File change and Blob"). |
| Account | TL4, SE1, SE3 to SE5, TU1 to TU4, RE1, DE1 | Defined (Account), scoped to one Provider instance. | Section 2: the authors of items are always available. | Covered. |
| Issue, of a GitLab or a Jira ITS Source | TL1, TL3, TL4, SE1, SE4, SE5, PM1 to PM4, TU1 to TU4, RE1, DE1 | Defined (Issue). | Core entity. Jira: `search/jql` and `expand=changelog` (research file, section B.1). | Covered for GitLab. Covered for Jira as documented but not yet tested with a token (goal G18). |
| Change Request | TL1, TL3, TL4, SE1, SE4, PM2, TU1, TU2, RE1, DE1 | Defined (Change Request). | Core entity. | Covered. |
| Pipeline Run, with Commit, outcome, start time and finish time, and the retries of its Pipeline Jobs | TL1 to TL3, TL5, TL6, SE1, SE2, PM1, PM2, RE1, DE1 | Defined (Pipeline Run, Pipeline Job). | Core entity. GitLab stores no attempt of a pipeline ([`gitlab-ci-retries.md`](../research/gitlab-ci-retries.md), section 9). | Covered. Decision (Product Owner, 2026-11-21; [`ci.md`](./domains/ci.md), section "Pipeline Run and Pipeline Job"): a Pipeline Run has no attempt number, and a retry adds Pipeline Jobs to the Pipeline Run. Decision (Product Owner, 2026-12-02): `core` derives the retried Pipeline Jobs and the retry count per job name ([`ci.md`](./domains/ci.md), section "Decision: retries of Pipeline Jobs", point 3). |
| Ref, as the target of a Change Request | TL1 | Defined (Ref). | Section 1.2: tags; branches are refs of git. | Covered. |
| Link: Change Request to Commit | TL1, TL3, SE1 | Defined (Link). | Core. | Covered. |
| Link: Commit to Pipeline Run | TL1 to TL3, SE1, SE2 | Defined (Link). | Core. | Covered. |
| Link: Change Request to the Issues that it closes, and Commit to Issue by Mention | TL1, TL3, SE1, PM2 | Defined (Link, Mention). | Core. | Covered. |
| Link: Jira ticket to the GitLab Issue that carries the same identifier | PM2, PM4 | Defined (Link), but a Link derived from a shared identifier is not in the glossary (change U19 of `vision.md`). | Not a Provider entity: the team writes the identifier by hand into both tickets. | Term gap. Decision (Product Owner, 2026-11-19): the team of JG copies tickets by hand and writes the same identifier into the Jira ticket and into the GitLab Issue, and `core` derives the Link of the pair by matching the identifier; no other Link between the two ITS Sources exists. Undecided: which field holds the identifier. |
| Ownership of a file, as the last Commit and Account per range of lines | SE3 to SE5, TU1 | Defined (Ownership). | Core. | Covered. |
| The earlier Commits that changed a line, not only the last Commit | SE1 | Ownership names only the Commit that last changed each range. | Core. | Time gap. Goal G14 of `vision.md` also gives only the last Commit. Decision (Product Owner, 2026-11-19): `core` computes the earlier Commits of a line on read from the stored diff hunks, newest first, in pages, and no new Fact stores them. |
| Test result per Pipeline Job: test name, outcome, duration, failure message | TL2, TL5, SE2 | Defined (Test result, "in one Pipeline Run"); goal G17 of `vision.md` is a Proposal. | Section 1.5 lists artifacts only; no test report API. For GitLab, [`gitlab-ci-retries.md`](../research/gitlab-ci-retries.md), section 6: the pipeline test report holds the current GitLab jobs only, and GitLab 19.4 or later serves the JUnit file of each GitLab job. | Provider gap for GitHub. Time gap for TL5, which needs the history of each test. Proposal (2026-11-23): a Test result belongs to a Pipeline Job ([`ci.md`](./domains/ci.md), section "Decision: retries of Pipeline Jobs", point 4). |
| Quality gate result of a Commit, from the QA Source kind (Sonar) | TL1, TL6 | The Source kind QA is a Proposal (goal G16); "quality gate result" is not a term. | Sonar is not in the catalog. | Term gap and Provider gap. |
| Merge conflict state of a Change Request, with the conflicting files | TL1 | Missing. Backlog item B25 owns the question. | Not listed. | Term gap and Provider gap. Decision (Product Owner, 2026-11-21; [`its.md`](./domains/its.md), section "Merge conflict state of a Change Request"): Observed facts of what the Provider states, the Canonical attribute `has conflicts` and one Fact per conflicting file; GitHub names no conflicting file. |
| Review approval of a Change Request | TL1 (Undecided) | Missing. | Section 1.5: GitLab `approvals` endpoint, tested 200 anonymously; GitHub has no separate approval object. | Term gap. Proposal: TL1 leaves approvals out until the Product Owner decides. |
| Sprint, iteration or milestone, and the Issues that belong to it | PM1, PM3 | Missing. | Catalog sections 1.2 and 1.4: GitLab milestones and iterations. Research file, section B.3: Jira sprints through the Agile API, which needs authentication; [`public-jira-instances.md`](../research/public-jira-instances.md), section 3a: an authenticated read on Jira Data Center returned boards, sprints and the issues of a sprint, and the changelog records each move of an issue between sprints. | Term gap. Provider gap closed for Jira Data Center; Jira Cloud is not tested. Decision (Product Owner, 2026-11-21; [`its.md`](./domains/its.md), section "Milestone and Sprint"): two kinds of entity, Milestone and Sprint. |
| Epic, and Jira version (release) of an Issue | PM1 | Missing. | Research file, sections B.1 and B.3: Jira epics and `fixVersions`; catalog section 1.4: GitLab epics at group scope. | Term gap. |
| Time estimate of an Issue: GitLab `time_estimate`, Jira `originalEstimate` and `remainingEstimate` | PM1, PM3, TU3 | Missing. | Research file, sections A.2 and B.1: GitLab REST `time_stats` and GraphQL, Jira `timetracking`. | Term gap. Time gap: the remaining estimate changes over time. |
| Status category of an Issue (open or closed) | PM1, TU2 | The glossary has no rule for a closed Issue. | Research file, section B.1: Jira `/status` and `/statuscategory`. | Covered. Decision (Product Owner, 2026-11-20): the Status category of `CONTEXT.md`; a Jira status yields the Status category of its Jira status category, and, until the read view of a Project says otherwise, done counts as closed ([`its.md`](./domains/its.md), section "Issue and Status category"). Evidence: every one of 48 randomly sampled Jira issues has a status category (Done, To Do or In Progress), [`public-jira-instances.md`](../research/public-jira-instances.md), section 3c. |
| Issue changelog of Jira: author, timestamp and changed fields per entry | TL4, PM1, TU4 | Missing for Jira. | Research file, section B.1: `/changelog` and `expand=changelog`. | Covered as a Reported fact, because each entry carries the provider timestamp `created`. Whether Jira removes entries is UNVERIFIED. |
| Assignee of an Issue, now and over time | TL4 | Missing as a term. | GitLab `assignees` and Jira `assignee` with its changelog items (research file, section D). | Term gap. Time gap for GitLab, because the catalog lists no assignment history. |
| Typed Link between two Issues (Blocks, Duplicate, Relate and the custom types of one Jira instance) | TL3, PM2 | A Link has no type. | Research file, section B.1: Jira `issuelinks` and `/issueLinkType`. | Covered. Decision (Product Owner, 2026-11-20): the Link type of `CONTEXT.md` ([`links.md`](./domains/links.md), section "Link types"). |
| Link that points outside the Sources of the Project, such as a Jira remote link to a GitLab URL | PM2 | Link is defined; the glossary does not say that a Link may name a target outside the Sources of the Project. | Research file, section B.1: Jira `/remotelink`. | Covered. Decision (Product Owner, 2026-11-20): the External reference of `CONTEXT.md` ([`links.md`](./domains/links.md), section "External reference"). |
| Visibility restriction per Source and per item: Jira issue security level, project role, worklog and comment visibility; GitLab `confidential` | PM2 and the deferred decision "Visibility per Source" in `roadmap.md` | Missing. | Research file, section B.4 and D: a token reads only what its own user may see. | Term gap and Provider gap: the Provider answers for the token user, never for a Reader of Binocular. |
| Custom field value of a Jira issue, such as `Story Points`, `Flickering Test` or `Pull Request Status` | PM1, PM3, TL5 | Missing. | [`public-jira-instances.md`](../research/public-jira-instances.md), section 3b: jira.xwiki.org defines 32 custom fields, and the changelog records their changes. | Term gap. Each Jira instance names its own custom fields, so no fixed mapping covers every instance. Undecided: whether the Operator maps a custom field of a Source to an element of the data model, and which custom fields the use cases need. The custom field `Development` holds only counts of pull requests and builds, no ids, so it can check a count but yields no Link ([`public-jira-instances.md`](../research/public-jira-instances.md), section 3c). |
| Jira Account | TL4, SE1, SE3 to SE5, TU1 to TU4 | Account is defined per Provider instance; Jira is a third identity namespace (`accountId` on Cloud, `name` and `key` on Data Center). | Research file, section B.4. | Covered. Undecided: matching a Jira Account to a GitLab Account stays outside the model, because Person is not modelled. |
| Time log: one GitLab time log or one Jira worklog, with author Account, date spent, seconds and optional summary | TU3, PM3 | Missing. | Research file, sections A.2 and B.2: GitLab GraphQL `timelogs` returns each entry, and the GitLab REST API returns totals only; Jira `/issue/{key}/worklog` returns each worklog. | Term gap. Time gap: a GitLab user can delete a time log and the Provider reports the deletion only as absence; Jira reports edits and deletions through `/worklog/updated` and `/worklog/deleted`. Decision (Product Owner, 2026-11-19): the backend indexes both the GitLab time logs and the GitLab system Notes that record time (for example "added 1h of time spent"). The Legacy mount serves the system Notes unchanged, so v1.0 shows the time tracking of today; the designed query contract computes time spent from the time logs. The two disagree after a user deletes a time log, because the system Note stays. Decision (Product Owner, 2026-11-19): constraint C17 of `vision.md` applies to time logs and worklogs; a full Indexing Run re-reads every time log of the Index window and records each missing time log as no longer present, and for Jira the run reads `/worklog/deleted`. |
| Run summary: skipped items per Source and per reason, and the difference from the Provider's total | RE2 | Defined (Run summary); the skipped counts follow with change U8 of `vision.md`. | Not a Provider entity. | Covered after change U8. |
| Source, Provider's own id and Indexing Run on every Fact | RE1 | Defined after change U7 of `vision.md` (goal G5). | Not a Provider entity. | Covered after change U7. |
| As-of time of each Source | TL1, TL2, TL3, RE2 | Defined (As-of time). | Not a Provider entity. | Covered. |
| Pseudonym of an Account | DE1, SE5 | Defined (Pseudonym). | Not a Provider entity. | Covered. The Legacy mount shows Pseudonyms only from v2.2. |
| Legacy export of one Project | DE2, RE1 | Defined (Legacy export). | Not a Provider entity. | Covered from v1.1. |

## Overview diagrams

Proposal: the two diagrams below draw the elements of the table "Elements" and the relations between the elements, at the level of detail that the team needs to discuss the data model. The diagrams are no data model: the data model on paper (G1 in [`kickoff.md`](../project/kickoff.md), constraint C1 of `vision.md`) settles every element, every attribute and every cardinality. The diagrams leave out the attributes of the elements (for example the time estimate, the status category, the assignee history, the custom field values and the visibility restrictions of an Issue) and every derived value of the section "Derived values".

### Diagram 1: Project, Source, Indexing Run and Fact

Diagram 1 shows how an Indexing Run turns the Sources of one Project into Facts about the entities of diagram 2.

```mermaid
flowchart LR
    project["Project"]
    source["Source<br/>Source kind VCS, ITS or CI<br/>QA is a Proposal, goal G16"]
    pinst["Provider instance<br/>for example gitlab.com"]
    run["Indexing Run"]
    summary["Run summary"]
    fact["Fact<br/>names its Source, the Provider's own id<br/>and its Indexing Run, goal G5"]
    entity["Entity of diagram 2<br/>Commit, Issue, Change Request,<br/>Note, Pipeline Run"]
    account["Account"]

    project -->|"binds 1..*"| source
    source -->|"is read at 1"| pinst
    run -->|"reads the Sources of 1"| project
    run -->|"writes 1 per Source it reads"| summary
    run -->|"records 0..*"| fact
    fact -->|"states something about 1"| entity
    entity -->|"refers by key to, B13 option A"| account
    account -->|"belongs to 1"| pinst
```

### Diagram 2: entities and Links

Diagram 2 groups the entities by the Source that holds them, for a Project with two ITS Sources: the internal GitHub or GitLab ITS Source of the team and the Jira ITS Source of the customer (goal G18 of `vision.md`). Only the GitHub or GitLab ITS Source holds Change Requests, because Jira has no Change Requests. A ticket that exists in both ITS Sources is two Issues, one per ITS Source, joined by a Link (goal G18, decision of 2026-11-20). The Account stands outside every group, because a Commit, an Issue, a Change Request, a Note, a time log and a worklog each refer to the Account of their author, and every Account belongs to the Provider instance of its Source.

- A green box with a solid border is an element with the verdict "Covered" in the table "Elements", or the Note, which `CONTEXT.md` defines and which the table "Elements" does not list.
- An orange box with a dashed border is an element with a Term gap or a Provider gap in the table "Elements".
- The blue box with a dotted border is the Ownership, which `core` computes from the diff hunks, which `core` in turn computes from the stored Blobs; neither is ever stored as a Fact (constraint C12 of `vision.md`).
- A thick arrow is a Link. A thin arrow is a relation that the Provider states inside one item, for example the parent Commits of a Commit.

```mermaid
flowchart LR
    subgraph VCS["VCS Source: git, GitHub or GitLab"]
        ref["Ref"]
        commit["Commit"]
        file["File change<br/>with old and new Blob"]
        own["Ownership<br/>per file per Commit"]
    end
    subgraph ITS["ITS Source of the team: GitHub or GitLab"]
        issue["Issue"]
        cr["Change Request"]
        note["Note"]
        timelog["Time log"]
        milestone["Milestone or iteration"]
        conflict["Merge conflict state"]
    end
    subgraph JIRA["ITS Source of the customer: Jira"]
        jissue["Issue"]
        jnote["Note"]
        worklog["Worklog"]
        sprint["Sprint, epic or Jira version"]
    end
    subgraph CI["CI Source: GitHub or GitLab"]
        pipe["Pipeline Run"]
        test["Test result"]
    end
    subgraph QA["QA Source: Sonar, Proposal"]
        gate["Quality gate result"]
    end
    account["Account"]

    ref -->|"points at 1"| commit
    commit -->|"has 0..* parent"| commit
    commit -->|"changes 0..*"| file
    file -.->|"core computes"| own
    own -->|"names per range of lines the last"| commit

    cr -->|"targets 1"| ref
    cr ==>|"Link: contains"| commit
    cr ==>|"Link: closes"| issue
    commit ==>|"Link from a Mention, #12"| issue
    note -->|"attached to 1"| issue
    note -->|"attached to 1"| cr
    timelog -->|"logged on 1"| issue
    issue -->|"belongs to 0..*"| milestone
    conflict -->|"state of 1"| cr

    commit ==>|"Link from a Mention, SHOP-123"| jissue
    jissue ==>|"Link: same shared identifier, goal G18"| issue
    jissue ==>|"Link: typed link, for example Blocks"| jissue
    jnote -->|"attached to 1"| jissue
    worklog -->|"logged on 1"| jissue
    jissue -->|"belongs to 0..*"| sprint

    pipe ==>|"Link: runs for 1"| commit
    test -->|"result of 1"| pipe
    gate -->|"analysis of 1"| commit

    commit -->|"author"| account
    issue -->|"author, assignee"| account
    cr -->|"author"| account
    note -->|"author"| account
    timelog -->|"author"| account
    jissue -->|"author, assignee"| account
    jnote -->|"author"| account
    worklog -->|"author"| account

    classDef covered fill:#e8f5e9,stroke:#2e7d32
    classDef gap fill:#fff3e0,stroke:#e65100,stroke-dasharray:6 4
    classDef derived fill:#e3f2fd,stroke:#1565c0,stroke-dasharray:2 2
    class ref,commit,file,issue,cr,note,jissue,jnote,pipe,account covered
    class timelog,milestone,worklog,sprint,conflict,test,gate gap
    class own derived
```

Reading notes for diagram 2:

- A Note of the GitHub or GitLab ITS Source is attached either to exactly 1 Issue or to exactly 1 Change Request, never to both. Diagram 2 draws the two possible targets as two arrows.
- The Link "same shared identifier" joins a Jira Issue and a GitLab Issue that carry the same identifier, and has a Term gap (goal G18, change U19 of `vision.md`). The two Issues of a pair stay two Issues, and no derived value adds the two Issues up (section "Derived values").
- The typed link between two Issues of one ITS Source (Blocks, Duplicate, Relate) has a Term gap. Diagram 2 draws the typed link only on the Jira Issue; a GitLab Issue has related Issues as well.
- `core` resolves the Mention "#12" to the GitHub or GitLab ITS Source and the Mention "SHOP-123" to the Jira ITS Source with the Jira project key `SHOP` (`CONTEXT.md`, Mention, Proposal).
- A Project with one ITS Source draws only one of the two ITS groups of diagram 2.
- The box "Changed file" is the File change of `CONTEXT.md`; the File is an entity of its own ([`vcs.md`](./domains/vcs.md), section "Commit, File, File change and Blob").

## Derived values

These values are no stored elements. Decision (Product Owner, 2026-11-19): the backend computes each value, as a named read-only query of the designed query contract, on read from the stored Facts, and no new Fact stores a value. The values arrive in v2.0, and v3.0 adds only the extension mechanism for further metrics (goal G12 of `vision.md`). Reason: an agent cannot reliably add up thousands of rows itself. Until `binocular-frontend-new` reads the designed query contract, `binocular-frontend-new` keeps its own computation (constraint C2), so a value exists twice for that time.

Decision (Product Owner, 2026-11-19): the answer to "did all members contribute equally" (TU1, SE5) shows three shares side by side per Account and no combined score: the share of Commits, the share of closed Issues plus merged Change Requests, and the share of the lines owned at the head Commit.

Decision (Product Owner, 2026-11-19): a week is an ISO week, from Monday 00:00 to the next Monday 00:00 (end exclusive), in UTC by default; the Operator may set a time zone per Project, for example `Europe/Vienna`.

Decision (Product Owner, 2026-11-19): the first batch of named derived values in v2.0 holds three values: the three contribution shares per Account, the weekly counts per Account, and the number of failing Pipeline Runs per week. The other values of the table below follow after the first batch.

Decision (Product Owner, 2026-11-20): every derived value that counts Issues, Change Requests, time logs or worklogs names the one ITS Source that the derived value counts, and no derived value adds up the two Issues of a ticket that exists in two ITS Sources ([`vision.md`](../project/vision.md), goal G18). The rule covers the three values of the first batch in v2.0. Example: for a Project with a GitLab ITS Source and a Jira ITS Source, "closed Issues per Account per week" exists once for the GitLab ITS Source and once for the Jira ITS Source, and the time spent exists once from the GitLab time logs and once from the Jira worklogs.

| Derived value | Needed by | Computed from | Verdict |
|---|---|---|---|
| Count of Commits, closed Issues and merged Change Requests per Account per week | TU2, TL6, PM1 | Commit, Issue, Change Request | Derived value. Undecided: who computes the value. |
| Share of Commits, share of closed Issues plus merged Change Requests, and share of the lines owned in a Project, per Account | TU1, SE4, SE5 | Commit, Issue, Change Request, Ownership of every file at the head Commit | Derived value. |
| Comparison of one Account with the other Accounts of the Project | SE5, TU1 | the two values above | Derived value. |
| Number of failing Pipeline Runs per week, and the trend of the quality gate result | TL6, PM1 | Pipeline Run, quality gate result | Derived value. |
| Run time per test and per suite over time, and the tests that passed and failed on one Commit (flaky tests) | TL5 | test result | Derived value and Time gap. |
| Time spent per Issue and per Account per week | TU3, PM1, PM3 | time log | Derived value. |
| Lines or files changed per Account per directory | TU4 | diff hunks of each changed file | Derived value. |

## Freshness

Proposal: only the use cases about the state of a running build need a fresh As-of time. The longest age stays Undecided until the pilot with the team of JG (`use-cases.md`, freshness rule).

| Use case | Source kind | Why the age matters | Verdict |
|---|---|---|---|
| TL1, TL2, TL3, SE2 | CI | The user asks "has the build of this Commit finished". Non-goal N9 of `vision.md` has no webhooks, so the data is as old as the latest Indexing Run. | Freshness gap. Decision (Product Owner, 2026-11-19): for the pilot the user starts an Indexing Run from the consumer and follows its progress (`use-cases.md`, freshness rule). |
| every other use case | VCS, ITS | No grilled answer names an age. | Undecided: the longest age; the pilot settles the age. |

## Order of the missing elements

Decision (Product Owner, 2026-11-19): the contributors close the gaps of finding 2 in this order, cheapest first: (1) the merge conflict state of a Change Request with the conflicting files (TL1; backlog item B25 of `story-map.md`), (2) the test results per Pipeline Run (TL2, TL5, SE2; goal G17), (3) sprints, iterations and milestones (PM1, PM3), (4) the quality gate results (TL1, TL6; goal G16), because the quality gate results need the new Source kind QA and the Sonar API. Undecided: the release of each element.

## Findings

1. Eight elements are covered by the glossary: Commit, Account, Issue, Change Request, Pipeline Run, Ref, Ownership and the Links between them.
2. Five elements have no glossary term: test results, quality gate results, merge conflict state, sprints, iterations or milestones, and time logs. Only time logs and sprints have a documented Provider API; the other three have none in the catalog. Review approvals are a sixth gap, which TL1 leaves out for now.
3. The Ownership gives only the last Commit of a line. SE1 asks for the history of the line, so the data model needs a read of the earlier Commits of a line.
4. Nine of the 23 use cases (TU1, TU2, TU4, TL5, TL6, SE4, SE5, PM1 and PM3) depend on derived values, while metrics arrive in v3.0 (goal G12).
5. Four use cases (TL1 to TL3, SE2) need CI data that is minutes old, while non-goal N9 allows only the data of the latest Indexing Run.
6. The catalog covers no Provider API for test results, Sonar or the merge state of a Change Request. GitLab time logs are readable only through GraphQL, not through REST.
7. A GitLab user can delete a time log, and GitLab records no change time for it. A full Indexing Run must re-read every time log of the Index window to see deletions (research file, section A.2).
8. A token reads only what its own user may see, so a hidden Jira item looks like a missing item. The Run summary cannot count such an item as skipped, which meets the anti-goal of `vision.md`. Decision (Product Owner, 2026-11-19): the Run summary names the token user of each Source and states the limit, and `vision.md`, section "Known limits", records the limit.
