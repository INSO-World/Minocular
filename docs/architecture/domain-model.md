# Domain model

This file owns the parts of the domain model of Binocular that span the domain areas: the key of an entity inside its Project, the entities at a glance, the diagrams of the class fields of `ci`, `its` and `vcs`, the worked example, the index of the invariants and the consistency boundaries (items G1, G2, D7 and D8 of [`kickoff.md`](../project/kickoff.md)). Each domain area owns its own rules in one file of [`domains/`](./domains/README.md). The words are the glossary [`CONTEXT.md`](../../CONTEXT.md). The input is the table "Elements" of [`data-needs.md`](./data-needs.md). The reasons for each decision are in [ADR 0002](../adr/0002-append-only-facts-with-core-projections.md).

The Product Owner settles the domain model in the domain-modeling session that started on 2026-11-20, one question at a time. A section without a decision says "Undecided:" and names the question.

## The key of an entity inside its Project

Decision (Product Owner, 2026-11-20; [ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "entity identity"): inside one Project, an entity is identified by the key that its Provider gives the item, and each Fact keeps the Source that recorded the Fact. An item whose Provider key is unique only inside one Source, such as the Issue number `#12`, has the Source in its key. An item whose Provider key is unique without a Source, such as the hash of a Commit, has no Source in its key.

Decision (Product Owner, 2026-11-27; [ADR 0008](../adr/0008-entity-classes-and-the-iid.md)): the key of each kind of entity is the nested type `Key` of the class of the entity, such as `Commit.Key("abc123")`, and every entity has an iid in addition to its key (`CONTEXT.md`, Iid).

| Kind of entity | Key inside the Project | Example | Two Sources of one Project hold the same Provider key |
|---|---|---|---|
| Commit | the hash | `abc123` | One Commit `abc123` with the Facts of the origin and of the fork. |
| Account | the Provider instance and the Provider's own key of the identity | (`git`, `alice@example.org`); (`github.com`, user id `583231`) | One Account, when both Sources belong to one Provider instance. |
| File | the Source and the path | (VCS Source `binocular-backend`, `README.md`) | Two Files: `README.md` of `binocular-backend` and `README.md` of `binocular-frontend`; also two Files for `src/Main.kt` of an origin and of its fork. |
| File change | the source Commit, the target Commit and the File of the File change; the File of the new path, or the File of the old path when the kind of change is deleted | (source `abc122`, `abc123`, (VCS Source `binocular-backend`, `README.md`)) | Two File changes of the Commit `abc123`, because the File `README.md` of the origin and the File `README.md` of the fork are two Files. |
| Blob | the hash | `9f2e41…` | One Blob. |
| Branch | the Source and the name without `refs/heads/` | (VCS Source of the origin, `main`) | Two Branches: `main` of the origin and `main` of the fork. |
| Tag | the Source and the name without `refs/tags/` | (VCS Source of the origin, `v1`) | Two Tags: `v1` of the origin and `v1` of the fork. |
| Issue | the Source and the Provider's number | (GitLab ITS Source S, `#12`); (Jira ITS Source J, `SHOP-123`) | Two Issues. |
| Change Request | the Source and the Provider's number | (GitLab ITS Source S, `!214`) | Two Change Requests. |
| Note | the Source and the Provider's id | (GitLab ITS Source S, note `9001`) | Two Notes. |
| Pipeline Run | the Source and the Provider's id | (GitLab CI Source C, pipeline `77012`) | Two Pipeline Runs. |
| Pipeline Job | the Source and the Provider's id | (GitLab CI Source C, job `501`) | Two Pipeline Jobs. |
| Test case | the Source, the suite name, the class name and the test name | (GitLab CI Source C, `unit`, `LoginTest`, `rejectsBadPassword`) | Two Test cases. |
| Test result | the Pipeline Run and the Test case | ((C, pipeline `77012`), (C, `unit`, `LoginTest`, `rejectsBadPassword`)) | Two Test results. |
| Milestone | the Source and the Provider's id | (GitLab ITS Source S, milestone `v2.0` with id `311`) | Two Milestones, also for one GitLab group milestone that two ITS Sources show. |
| Sprint | the Source and the Provider's id | (Jira ITS Source J, sprint `4711`) | Two Sprints, also for one Jira sprint that holds Issues of two ITS Sources. |
| Quality analysis | the Source and the Provider's key of the analysis | (QA Source Q, analysis `AX-1`) | Two Quality analyses. |
| Label | the Source and the name | (GitHub ITS Source G, `bug`) | Two Labels: `bug` of one ITS Source and `bug` of the other ITS Source. |
| Provider event | the Source and the Provider's id | (Jira ITS Source S, changelog entry `10023`); (GitHub ITS Source G, event `501`) | Two Provider events. |

Decision (Product Owner, 2026-11-30): the number in the key of an Issue or a Change Request holds the sign that the Provider writes in front of the number: `#12` for a GitHub Issue or a GitLab Issue, `#215` for a GitHub Change Request, `!214` for a GitLab Change Request. The number of a Jira Issue is its Jira issue key, such as `SHOP-123`.

Decision (Product Owner, 2026-11-30): the hash in the key of a Commit or of a Blob holds lowercase hexadecimal digits, as git writes the hash. `core` converts each uppercase letter of the hash to lowercase, and rejects a hash that is empty or holds a character that is no hexadecimal digit. Example: the hash `ABC123` and the hash `abc123` yield one Commit key, `abc123`.

Decision (Product Owner, 2026-11-30): a Branch and a Tag are two kinds of entity, because git allows a Branch `v1` and a Tag `v1` in one Source. `Ref` is the common type of a Branch and a Tag.

Example: the GitLab ITS Source S of Project P reports that the Change Request `!214` contains `abc123`. The Link of `!214` points at the one Commit `abc123` of P, whichever VCS Source of P holds the Commit.

Decision (Product Owner, 2026-12-02): a File change belongs to exactly one Commit, the target Commit of the diff that produced the File change; the diff compares the target Commit with one source Commit, or with the empty tree when the target Commit has no parent Commit. The key of a File change holds the source Commit, the target Commit and the File, and `EntityKey.canonicalParts` encodes the parts in that order. Keeping the source Commit in the key lets a later decision to diff a merge Commit against more parents add new File changes without changing any existing iid. The VCS Source compares a merge Commit with only its first parent ([`vcs.md`](domains/vcs.md), section "Commit, File, File change and Blob", point 1), so the source Commit of every stored File change follows from its target Commit. The key of a File change of a diff against the empty tree holds no source Commit; `EntityKey.canonicalParts` holds the empty text in the place of the absent source Commit, as the absent host of a Provider instance in the key of an Account ([ADR 0008](../adr/0008-entity-classes-and-the-iid.md)).


## Entities at a glance

Item G1 of [`kickoff.md`](../project/kickoff.md): every kind of entity, its Links, the attributes that the decisions of the domain-area docs name, and the Identifying attributes ([ADR 0006](../adr/0006-pseudonymization-layer.md)). Proposal: the table and the diagram below; each row restates only decisions of the domain-area docs in [`domains/`](./domains/README.md), and the contributors confirm the table in the walk-through of kickoff Phase 2. The column "Class in `core`" names the class of each kind of entity under the package `at.ac.inso.busy.binocular.core` ([ADR 0008](../adr/0008-entity-classes-and-the-iid.md), decision 1). The section "The key of an entity inside its Project" owns the keys.

Undecided: the complete list of Canonical attributes of each kind of entity; v1.0 interprets only the Canonical attributes that the 23 queries of `binocular-frontend-new` read (constraint C2 of [`vision.md`](../project/vision.md)), and step R1 of [`roadmap.md`](../project/roadmap.md) names them.

| Kind of entity | Class in `core` | Source kind | Attributes that the decisions name | Identifying attributes | Baseline facts |
|---|---|---|---|---|---|
| Commit | `vcs.domain.Commit` | VCS; an ITS Source may add Facts ([`vcs.md`](./domains/vcs.md), section "A Commit that no VCS Source holds") | message, author name, author email, author date, author UTC offset, committer name, committer email, committer date, committer UTC offset ([`vcs.md`](./domains/vcs.md), point 7), parent Commits, `web URL` ([`vcs.md`](./domains/vcs.md), section "Web URL of a Commit and a File") | author name, author email, committer name, committer email; the message is free text (ADR 0006, guarantee 3) | none: a VCS walk has no Truncated history |
| File | `vcs.domain.File` | VCS | path, `web URL` ([`vcs.md`](./domains/vcs.md), section "Web URL of a Commit and a File") | none | none |
| File change | `vcs.domain.FileChange` | VCS | source Commit, target Commit, old path, new path, kind of change, old Blob, new Blob, rename setting | none | none |
| Blob | `vcs.domain.Blob` | VCS | content | Undecided ([`vcs.md`](./domains/vcs.md), section "Commit, File, File change and Blob") | none |
| Branch | `vcs.domain.Branch`, a `Ref` | VCS | points at (Observed) | none | none |
| Tag | `vcs.domain.Tag`, a `Ref` | VCS | points at (Observed) | none | none |
| Account | `accounts.domain.Account` | ITS, CI; git Accounts derived by `core` | name, email, login, Provider user id, avatar, `web URL` ([`accounts.md`](./domains/accounts.md), section "Web URL of an Account") | every attribute of an Account | none |
| Issue | `its.domain.Issue` | ITS | number, title, body, `state`, Status category (derived), `labelled[Label …]`, `assigned to[Account …]`, `targets[Milestone …]`, `planned in[Sprint …]`, `present`, `created time`, `closed time`, `updated time`, `web URL` ([`its.md`](./domains/its.md), section "Created, closed and updated time, and the web URL") | none: every person is a Link to an Account; title and body are free text | number, title, author, state |
| Change Request | `its.domain.ChangeRequest` | ITS | number, title, body, `state`, `contains[Commit …]`, `has conflicts`, `conflicting file[…]`, `labelled[Label …]`, `assigned to[Account …]`, `present`, `created time`, `closed time`, `updated time`, `web URL`, `source Ref`, `target Ref` ([`its.md`](./domains/its.md), section "Created, closed and updated time, and the web URL") | none: every person is a Link to an Account | number, title, author, state |
| Note | `its.domain.Note` | ITS | body, `system`, `present`, `created time`, `updated time` ([`its.md`](./domains/its.md), section "Created, closed and updated time, and the web URL") | none: the author is a Link to an Account; the body is free text | none |
| System Note | `its.domain.Note` with `system` `true` | ITS | as a Note, with `system` `yes` | as a Note | as a Note |
| Provider event | `its.domain.ProviderEvent` | ITS, CI | the Provider attributes of the change | none: the author is the Link "authored by" to an Account | none |
| Label | `its.domain.Label` | ITS | name, color, description, `present` | none | none |
| Milestone | `its.domain.Milestone` | ITS | title, due date, `state`, `present` | none | none |
| Sprint | `its.domain.Sprint` | ITS | name, start, end, `state`, `present` | none | none |
| Pipeline Run | `ci.domain.PipelineRun` | CI | status, `runs for[Commit …]`, `present`, `created time`, `updated time`, `started time`, `finished time`, `committed time`, `duration` ([`ci.md`](./domains/ci.md), section "Created, updated, started, finished and committed time, and the duration") | none | none |
| Pipeline Job | `ci.domain.PipelineJob` | CI | name, status, the Provider attribute `run_attempt` (GitHub; [`ci.md`](./domains/ci.md), section "Pipeline Run and Pipeline Job"), `part of[Pipeline Run …]`, `stage`, `created time`, `finished time` ([`ci.md`](./domains/ci.md), section "Created, updated, started, finished and committed time, and the duration") | none | none |
| Test case | `ci.domain.TestCase` | CI, Proposal (goal G17) | suite name, class name, test name, `present` | none | none |
| Test result | `ci.domain.TestResult` | CI, Proposal (goal G17) | outcome, duration, failure message, `part of[Pipeline Run …]`, `result of[Test case …]` | none; the failure message is free text | none |
| Quality analysis | `qa.domain.QualityAnalysis` | QA, Proposal (goal G16) | quality gate status, `measure[…]`, branch, Change Request, `runs for[Commit …]` | none | none |
| External reference | `links.domain.ExternalReference` | any | URL | none | none |

Every Provider attribute without an Attribute mapping counts as an Identifying attribute, in addition to the column "Identifying attributes" ([ADR 0006](../adr/0006-pseudonymization-layer.md), amendment "unmapped Provider attributes").

```mermaid
classDiagram
    FileChange "0..*" --> "1" Commit : changed in
    FileChange "0..*" --> "1" File : of
    FileChange "0..*" --> "0..1" Blob : old content
    FileChange "0..*" --> "0..1" Blob : new content
    File "0..*" --> "0..*" File : renamed to
    Ref <|-- Branch
    Ref <|-- Tag
    Ref "0..*" --> "1" Commit : points at
    Commit "0..*" --> "1" Account : authored by
    Issue "0..*" --> "1" Account : authored by
    Issue "0..*" --> "0..*" Account : assigned to
    Issue "0..*" --> "0..*" Label : labelled
    Issue "0..*" --> "0..*" Milestone : targets
    Issue "0..*" --> "0..*" Sprint : planned in
    ChangeRequest "0..*" --> "1" Account : authored by
    ChangeRequest "0..*" --> "0..*" Account : assigned to
    ChangeRequest "0..*" --> "0..*" Label : labelled
    ChangeRequest "0..*" --> "0..*" Commit : contains
    ChangeRequest "0..*" --> "0..*" Issue : closes
    Commit "0..*" --> "0..*" Issue : closes or mentions
    Note "0..*" --> "0..1" Issue : on
    Note "0..*" --> "0..1" ChangeRequest : on
    Note "0..*" --> "1" Account : authored by
    ProviderEvent "0..*" --> "0..1" Account : authored by
    PipelineRun "0..*" --> "1" Commit : runs for
    PipelineJob "0..*" --> "1" PipelineRun : part of
    TestResult "0..*" --> "1" PipelineRun : part of
    TestResult "0..*" --> "1" TestCase : result of
    QualityAnalysis "0..*" --> "1" Commit : runs for
    Issue "0..*" --> "0..*" ExternalReference : relates to
```

Reading the diagram: each box except `Ref` is a kind of entity of one Project; `Ref` is the common type of a Branch and a Tag ([ADR 0008](../adr/0008-entity-classes-and-the-iid.md), decision 1). Each line of the diagram with a hollow triangle shows that a Branch or a Tag is a Ref. Each line of the diagram with an arrowhead is a Link type of [`links.md`](./domains/links.md), section "Link types", drawn in the direction in which the store holds the Link and read in both directions, with the UML multiplicity at each end. The diagram leaves out the Source of each Fact and the Facts themselves. A Note is on exactly one Issue or exactly one Change Request, so exactly one of the two lines from a Note holds for each Note. A Provider event has no Account when the Provider records the event without an author.

## Class fields of `ci`, `its` and `vcs`

The three diagrams below show the types that the packages `ci.domain`, `its.domain` and `vcs.domain` of `core` declare, and the port `DiffEngine` of `vcs`. The code of `core` owns each field and each type. A pull request that changes one of these fields or types also changes the matching diagram.

Reading the three diagrams:

- `<<Entity>>` marks the class of a kind of entity. Each class of a kind of entity extends the class `Entity`, which derives the property `iid` of the class ([ADR 0008](../adr/0008-entity-classes-and-the-iid.md), decision 7). No diagram repeats the property `iid`.
- `<<abstract>>` marks the abstract class `Ref`, the common type of a Branch and a Tag. `Ref` extends the class `Entity` and is no kind of entity ([ADR 0008](../adr/0008-entity-classes-and-the-iid.md), decision 1). A line with a hollow triangle at `Ref` shows that the class `Branch` or the class `Tag` extends `Ref` and has every field of `Ref`.
- `key.x` is the field `x` of the nested type `Key` of the class.
- `?` marks a field that may be `null`.
- `<<external>>` marks a class of a domain area that the diagram does not describe.
- Each solid line with an arrowhead starts at the class with the field and ends at the class that the field names, with the UML multiplicity at each end. A field of the type `Key` holds the key of the target, not an object of the target class.
- A dashed line shows a type that the port `DiffEngine` uses or returns.

A multiplicity in these three diagrams describes a field of a class. A multiplicity in the diagram of the section "Entities at a glance" describes a Link. Example: in the diagram of the section "Entities at a glance", the Link "points at" of a Ref has the multiplicity `1`. The field `Ref.pointsAt` has the multiplicity `0..1`, because the field is `null` while no Fact states the Commit ([ADR 0008](../adr/0008-entity-classes-and-the-iid.md), decision 2).

### `ci`

```mermaid
classDiagram
    direction LR

    class PipelineRun {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.providerId : String
        status : String?
        present : Boolean?
        runsFor : Commit.Key?
    }
    class PipelineJob {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.providerId : String
        name : String?
        status : String?
        partOf : PipelineRun.Key?
    }
    class TestCase {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.suiteName : String
        key.className : String
        key.testName : String
        present : Boolean?
    }
    class TestResult {
        <<Entity>>
        project : ProjectId
        key.pipelineRun : PipelineRun.Key
        key.testCase : TestCase.Key
        outcome : String?
        duration : Duration?
        failureMessage : String?
    }
    class Commit {
        <<external>>
    }

    PipelineRun "0..*" --> "0..1" Commit : runsFor
    PipelineJob "0..*" --> "0..1" PipelineRun : partOf
    TestResult "0..*" --> "1" PipelineRun : key.pipelineRun
    TestResult "0..*" --> "1" TestCase : key.testCase
```

### `its`

A Note is on at most one Issue or at most one Change Request: the class `Note` rejects a value in both fields `onIssue` and `onChangeRequest`.

```mermaid
classDiagram
    direction LR

    class Issue {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.number : String
        title : String?
        body : String?
        state : String?
        statusCategory : StatusCategory?
        present : Boolean?
        author : Account.Key?
        assignees : Set~Account.Key~
        labels : Set~Label.Key~
        milestones : Set~Milestone.Key~
        sprints : Set~Sprint.Key~
        externalReferences : Set~ExternalReference.Key~
    }
    class ChangeRequest {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.number : String
        title : String?
        body : String?
        state : String?
        present : Boolean?
        hasConflicts : Boolean?
        conflictingFiles : Set~String~
        author : Account.Key?
        assignees : Set~Account.Key~
        labels : Set~Label.Key~
        commits : Set~Commit.Key~
        closes : Set~Issue.Key~
    }
    class Note {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.providerId : String
        body : String?
        system : Boolean?
        present : Boolean?
        author : Account.Key?
        onIssue : Issue.Key?
        onChangeRequest : ChangeRequest.Key?
    }
    class ProviderEvent {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.providerId : String
        author : Account.Key?
    }
    class Label {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.name : String
        color : String?
        description : String?
        present : Boolean?
    }
    class Milestone {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.providerId : String
        title : String?
        dueDate : Instant?
        state : String?
        present : Boolean?
    }
    class Sprint {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.providerId : String
        name : String?
        start : Instant?
        end : Instant?
        state : String?
        present : Boolean?
    }
    class StatusCategory {
        <<value>>
        name : String
    }
    class Account {
        <<external>>
    }
    class Commit {
        <<external>>
    }
    class ExternalReference {
        <<external>>
    }

    Issue "0..*" --> "0..1" StatusCategory : statusCategory
    Issue "0..*" --> "0..*" Label : labels
    Issue "0..*" --> "0..*" Milestone : milestones
    Issue "0..*" --> "0..*" Sprint : sprints
    Issue "0..*" --> "0..*" ExternalReference : externalReferences
    Issue "0..*" --> "0..1" Account : author
    Issue "0..*" --> "0..*" Account : assignees
    ChangeRequest "0..*" --> "0..*" Issue : closes
    ChangeRequest "0..*" --> "0..*" Label : labels
    ChangeRequest "0..*" --> "0..*" Commit : commits
    ChangeRequest "0..*" --> "0..1" Account : author
    ChangeRequest "0..*" --> "0..*" Account : assignees
    Note "0..*" --> "0..1" Issue : onIssue
    Note "0..*" --> "0..1" ChangeRequest : onChangeRequest
    Note "0..*" --> "0..1" Account : author
    ProviderEvent "0..*" --> "0..1" Account : author
```

### `vcs`

The constructor of the class `Blob` receives the content of the Blob, and no Fact states the content ([ADR 0008](../adr/0008-entity-classes-and-the-iid.md), decision 6). The field `bytes` of `Blob` is private, and the function `content()` returns a copy of `bytes`.

```mermaid
classDiagram
    direction LR

    class Commit {
        <<Entity>>
        project : ProjectId
        key.hash : String
        message : String?
        authorName : String?
        authorEmail : String?
        authorDate : Instant?
        authorUtcOffset : ZoneOffset?
        committerName : String?
        committerEmail : String?
        committerDate : Instant?
        committerUtcOffset : ZoneOffset?
        parents : List~Commit.Key~
        author : Account.Key?
    }
    class File {
        <<Entity>>
        project : ProjectId
        key.sourceId : SourceId
        key.path : String
        renamedTo : Set~File.Key~
    }
    class FileChange {
        <<Entity>>
        project : ProjectId
        key.source : Commit.Key?
        key.target : Commit.Key
        key.file : File.Key
        oldPath : String?
        newPath : String?
        kindOfChange : KindOfChange?
        oldBlob : Blob.Key?
        newBlob : Blob.Key?
        renameSetting : String?
    }
    class KindOfChange {
        <<enumeration>>
        ADDED
        MODIFIED
        DELETED
        RENAMED
    }
    class Ref {
        <<abstract>>
        project : ProjectId
        key.sourceId : SourceId
        key.name : String
        pointsAt : Commit.Key?
    }
    class Branch {
        <<Entity>>
    }
    class Tag {
        <<Entity>>
    }
    class Blob {
        <<Entity>>
        project : ProjectId
        key.hash : String
        bytes : ByteArray
    }
    class CommitStub {
        commit : Commit.Key
        parents : List~Commit.Key~
    }
    class DiffEngine {
        <<interface>>
        diffHunks(oldContent, newContent, algorithm) List~DiffHunk~
    }
    class DiffAlgorithm {
        <<enumeration>>
        HISTOGRAM
        MYERS
    }
    class DiffHunk {
        oldStart : Int
        oldLines : Int
        newStart : Int
        newLines : Int
    }
    class Account {
        <<external>>
    }

    Commit "0..*" --> "0..*" Commit : parents
    Commit "0..*" --> "0..1" Account : author
    File "0..*" --> "0..*" File : renamedTo
    FileChange "0..*" --> "0..1" Commit : key.source
    FileChange "0..*" --> "1" Commit : key.target
    FileChange "0..*" --> "1" File : key.file
    FileChange "0..*" --> "0..1" Blob : oldBlob
    FileChange "0..*" --> "0..1" Blob : newBlob
    FileChange "0..*" --> "0..1" KindOfChange : kindOfChange
    Ref <|-- Branch
    Ref <|-- Tag
    Ref "0..*" --> "0..1" Commit : pointsAt
    CommitStub "0..*" --> "1" Commit : commit
    CommitStub "0..*" --> "0..*" Commit : parents
    DiffEngine ..> DiffAlgorithm : uses
    DiffEngine ..> DiffHunk : returns
```

## Worked example

Item G2 of [`kickoff.md`](../project/kickoff.md): three scenes from the Facts to the Current state and the Links. Every row applies the decisions of the domain-area docs in [`domains/`](./domains/README.md); a scene that does not fit is a change of the domain model.

### Scene 1: an Issue is opened, relabelled, closed and reopened

Project P declares the GitHub ITS Source G. The user `alice` opens the GitHub Issue `#12` at 2026-11-01T09:00Z. GitHub then records five events on `#12`: event `501`, `labeled` "bug" by `bob` at 2026-11-02T10:00Z; event `502`, `labeled` "ui" by `bob` at 2026-11-03T10:00Z; event `503`, `unlabeled` "bug" by `bob` at 2026-11-05T10:00Z; event `504`, `closed` by `alice` at 2026-11-06T16:00Z; event `505`, `reopened` by `carol` at 2026-11-08T08:00Z.

The full Indexing Run R7 reads G at 2026-11-07T10:00Z and appends these Facts:

| # | Fact (Source, entity, attribute, value, from, Reported or observed, Provider's own id) | Provider event with the Link "authored by" |
|---|---|---|
| 1 | (G, Issue `#12`, `state`, `open`, 2026-11-01T09:00Z, Reported, `#12`) | none: the Issue `#12` has the Link "authored by" to the Account `alice` |
| 2 | (G, Issue `#12`, `labelled[Label bug]`, `yes`, 2026-11-02T10:00Z, Reported, `501`) | (G, `501`) authored by the Account `bob` |
| 3 | (G, Issue `#12`, `labelled[Label ui]`, `yes`, 2026-11-03T10:00Z, Reported, `502`) | (G, `502`) authored by the Account `bob` |
| 4 | (G, Issue `#12`, `labelled[Label bug]`, ∅, 2026-11-05T10:00Z, Reported, `503`) | (G, `503`) authored by the Account `bob` |
| 5 | (G, Issue `#12`, `state`, `closed`, 2026-11-06T16:00Z, Reported, `504`) | (G, `504`) authored by the Account `alice` |

The Current state of `#12` after R7: the `state` `closed`, the Status category done ([`its.md`](./domains/its.md), section "Issue and Status category"), and the Label "ui".

The full Indexing Run R8 reads G at 2026-11-09T10:00Z. R8 reads the Facts of rows 1 to 5 again, and the store appends none of them, because the store holds each Fact identity ([`recording.md`](./domains/recording.md), section "Fact identity"). R8 appends one Fact:

| # | Fact (Source, entity, attribute, value, from, Reported or observed, Provider's own id) | Provider event with the Link "authored by" |
|---|---|---|
| 6 | (G, Issue `#12`, `state`, `open`, 2026-11-08T08:00Z, Reported, `505`) | (G, `505`) authored by the Account `carol` |

The Current state of `#12` after R8: the `state` `open`, the Status category to do, and the Label "ui". The Facts of `#12` in time order give the history: to do from 2026-11-01T09:00Z, done from 2026-11-06T16:00Z, to do from 2026-11-08T08:00Z.

### Scene 2: a Commit that says "fixes #12" is indexed before the Issue

Project P declares the VCS Source V and the GitLab ITS Source S. The Commit `abc123` of V, authored and committed by `alice@example.org` at 2026-11-19T15:00:00+01:00, has the message "fixes #12", and `main` of V points at `abc123`.

| # | Indexing Run | Facts that the store appends | Links after the Indexing Run |
|---|---|---|---|
| 1 | R7 reads V at 2026-11-20T10:00Z. | (V, Commit `abc123`, message, "fixes #12", 2026-11-19T14:00:00.000Z, Reported, `abc123`), the other Facts of `abc123`, and the Observed fact (V, Ref `main`, points at, `abc123`, 2026-11-20T10:00Z, Observed). | `core` finds the Mention "#12" in the stored message through the `MentionFinder` of S ([`links.md`](./domains/links.md), section "Mention"). The store holds no Issue (S, `#12`), so the Link `mentions` with the keyword `fixes` from `abc123` to (S, `#12`) is an unresolved Link. |
| 2 | R8 reads S at 2026-11-21T10:00Z. | (S, Issue `#12`, `state`, `opened`, 2026-11-15T08:00Z, Reported, `#12`) and the other Facts of `#12`. | `core` resolves the unresolved Link `mentions` of the target (S, `#12`) from `abc123` to the Issue (S, `#12`) ([`links.md`](./domains/links.md), section "Mention"). No Fact about the Link was appended in R7 or in R8. |

### Scene 3: one Commit in an origin and in its fork

Project P declares the origin VCS Source V, `github.com/INSO-World/Binocular`, and the fork VCS Source W, `github.com/alice/Binocular`. Both hold the Commit `abc123`, authored and committed by `alice@example.org` at 2026-11-02T07:00:00.000Z, and `main` of V and `main` of W both point at `abc123`.

| # | Indexing Run | Facts that the store appends | Current state after the Indexing Run |
|---|---|---|---|
| 1 | R7 reads V at 2026-11-20T10:00Z. | (V, Commit `abc123`, author email, `alice@example.org`, 2026-11-02T07:00:00.000Z, Reported, `abc123`), the other Facts of `abc123` from V, and (V, Ref `main`, points at, `abc123`, 2026-11-20T10:00Z, Observed). | One Commit `abc123` of P, a Reachable Commit of V. |
| 2 | R7 reads W at 2026-11-20T10:05Z. | (W, Commit `abc123`, author email, `alice@example.org`, 2026-11-02T07:00:00.000Z, Reported, `abc123`), the other Facts of `abc123` from W, and (W, Ref `main`, points at, `abc123`, 2026-11-20T10:05Z, Observed). The Fact identities differ from row 1 in the Source only. | One Commit `abc123` of P, a Reachable Commit of V and of W. The contribution share of the git Account `alice@example.org` counts `abc123` once, because a projection counts Commits, not Facts. |
| 3 | R8 reads W at 2026-11-21T10:00Z, after `alice` force-pushes `main` of W to `def456`, which does not reach `abc123`. | (W, Ref `main`, points at, `def456`, 2026-11-21T10:00Z, Observed) and the Facts of `def456` from W. | `abc123` stays one Commit of P with the Facts of V and of W. `abc123` is a Reachable Commit of V and no Reachable Commit of W. |

## Invariants

Item D7 of [`kickoff.md`](../project/kickoff.md): each rule that holds for every store and every Indexing Run, where Binocular enforces the rule, and the test that proves the rule; the invariants of all domain areas together are the test list of the contract suites and of the unit tests of `core`. Each rule cites the decision that owns the rule. Confirmed on 2026-12-02, when the skeleton of `core` compiles: the columns "Where Binocular enforces the rule" and "Test that proves the rule". The column "Where Binocular enforces the rule" agrees with the port interfaces and the types of `core` and with the contract suites of `core-testkit`. The column "Test that proves the rule" names the test that proves each rule; on 2026-12-02 the contract suites of `core-testkit` hold no test yet.

Decision (Product Owner, 2026-11-22): each invariant lives in the doc of the domain area that owns the rule, under its number. The table below is the index of all invariants. A new invariant takes the next free number, 22, and gets a row here and a row in the doc of its domain area in one change.

| Invariants | Domain area |
|---|---|
| 7, 21 | [`project.md`](./domains/project.md), section "Invariants" |
| 4, 5, 6, 17, 18, 20 | [`indexing.md`](./domains/indexing.md), section "Invariants" |
| 1, 2, 3, 8, 9, 10, 11, 12, 13, 15, 19 | [`recording.md`](./domains/recording.md), section "Invariants" |
| 14 | [`its.md`](./domains/its.md), section "Invariants" |
| 16 | [`pseudonymization.md`](./domains/pseudonymization.md), section "Invariants" |

## Consistency boundaries

Decision (Product Owner, 2026-11-21; item D8 of [`kickoff.md`](../project/kickoff.md)). Changed on 2026-11-26 by [ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "projections after the run": the answers to the questions "What is the transactional unit?" and "How consistent are the projections with the Facts?", and the scenario of row 1. Changed on 2026-11-27 by the amendment "Blob content and Cancellation" of ADR 0002: the answer to the question "What is the transactional unit?" names the Commit stubs and the Blobs.

| Question of item D8 | Answer |
|---|---|
| Is a Fact a domain event? | No. A Fact is one value of one attribute of one entity that one Source states ([`recording.md`](./domains/recording.md), section "The shape of a Fact"); [ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "shape of a Fact", rejects one typed event per kind of change. |
| What is the transactional unit? | One appended batch: the Facts of the batch, the Commit stubs of the batch, the Blobs of the batch and the Checkpoint of the batch. The store appends the whole batch or nothing (port `FactLog` of [`ports.md`](./ports.md)). Each chunk of a Rebuild is a transactional unit of its own ([`indexing.md`](./domains/indexing.md), section "Rebuild"). |
| Is there an aggregate on the write side of the Facts? | No. The one rule that the store checks when the store appends a Fact is the Fact identity: the store appends no Fact whose Fact identity the store already holds. Every rule across Facts, such as a Reachable Commit, a Fact `present, no`, a Link, a Mention, the diff hunks and the Ownership, is a projection, and `core` never checks such a rule when the store appends a Fact. |
| Is an Indexing Run an aggregate? | Yes, the only aggregate. The port `RunRegistry` of [`ports.md`](./ports.md) keeps the rules of an Indexing Run in one atomic call each: at most one active Indexing Run or Rebuild on its own per Project, with its Run lease ([ADR 0002](../adr/0002-append-only-facts-with-core-projections.md), amendment "concept review"), the check of the Index window with the Reset code of [ADR 0005](../adr/0005-index-window-and-reset.md), and the end of each Indexing Run as finished or Interrupted. |
| How consistent are the projections with the Facts? | The projections include the Facts of every Indexing Run up to the Rebuild marker (`CONTEXT.md`, Rebuild marker), and no Fact of a later Indexing Run. A Rebuild of the entities that the later Indexing Runs touched yields projections equal to the projections of a Rebuild of every entity ([`recording.md`](./domains/recording.md), invariant 13). |

| # | Starting point | What happens | Result |
|---|---|---|---|
| 1 | The store holds no Commit of VCS Source V of Project P. | Indexing Run R9 appends batch 1 of the Walk of Ref `main` with the Commit `abc123`, and the process dies before batch 2, which holds the Fact that Ref `main` points at `abc123`. The Checkpoint of `main` stays unset, because the Checkpoint of a Ref advances only after the whole Walk ([`indexing.md`](./domains/indexing.md), invariant 6). | The store keeps the Facts of batch 1. The projections do not include the Facts of batch 1, because R9 ended before its Rebuild, and the Rebuild marker stays at the Indexing Run before R9. After the Run lease of R9 has expired, the next Indexing Run R10 of P marks R9 as Interrupted, walks `main` again from the Commit that `main` points at, appends nothing for `abc123` because the store holds each Fact identity of `abc123`, and appends the Fact about Ref `main`. The Rebuild of R10 covers the Facts of R9 and R10: `abc123` is a Commit of P with the Facts of V, and a Reachable Commit. |
