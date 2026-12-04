# The state of the old backend

Researched 2026-12-02 from the old backend running locally at `http://localhost:48763/graphQl` (exact capitalisation `graphQl`), built from the image `ghcr.io/inso-world/binocular-database:3.12.test-data`. Introspection is enabled. Nothing here is inferred from the source of the old backend: every statement is either a response the endpoint returned, or a cross-check named as such. This file is a dated record, not a rule.

This file is the single home for the recorded state of the old backend. The accepted differences that the Legacy mount answers differently live in the section "Deviations from the Legacy backend" of each domain-area doc ([`vcs.md`](../architecture/domains/vcs.md), [`its.md`](../architecture/domains/its.md), [`ci.md`](../architecture/domains/ci.md), [`accounts.md`](../architecture/domains/accounts.md)).

## 1. How to talk to it

```sh
curl -s http://localhost:48763/graphQl -H 'Content-Type: application/json' \
  -d '{"query":"{ commits(page:1,perPage:1,sort:\"DESC\"){count data{sha}} }"}'
```

Scalar and argument behaviour that a rewrite must match:

| Thing | Observed behaviour | Proof |
|---|---|---|
| `Sort` scalar | A **string**, and the only accepted values are `"ASC"` / `"DESC"`. Anything else → `Must pass "ASC" or "DESC" for sort`. It is a direction only; the field is fixed per query (for `commits` it sorts by date). | `sort:"date"` → error; `sort:"DESC"` → newest first (`6629a56`, 2026-10-07), `sort:"ASC"` → oldest first (`9459356`, 2016-11-16) |
| `Timestamp` scalar (input) | Accepts `"2026-01-01"`, `"2026-01-01T00:00:00"`, `"2026-01-01T00:00:00.000Z"` and a raw JSON number (epoch millis). Rejects a numeric string: `Illegal ISO8601 date string: 1767225600000`. | `commits(since:…)` in five forms, counts 217 / 217 / 217 / 217 / error |
| `Timestamp` scalar (output) | **Two different formats.** Git objects: `2026-10-07T15:18:52.000Z` (with `.000Z`). ITS objects (issues, merge requests): `2026-11-04T15:45:03Z` (no millis). Build timestamps use the `.000Z` form. | `commits{date}` vs `issues{createdAt}` |
| Pagination | `page` and `perPage` are optional; **with no arguments the query returns every record** (`commits{count data{sha}}` → `count: 5094`, `data` length 5094). `perPage:0` → all rows. `page:0` → treated as page 1. `page` beyond the end → `data: []` with `count` still the total. `page:-1` → server error `LIMIT offset value is not a number or out of range`. | queries above |
| `count` | Total rows in the collection/filter, not the page length. | `commits(page:1,perPage:2){count}` → 5094 |
| `files(paths: [...])` | Path filter. `paths:[]` (empty list) → `count: 0`, i.e. it matches nothing rather than everything. | `files(paths:["README.md","package.json"])` → 2 rows; `paths:[]` → 0 |
| Not-found lookups | `commit(sha:)`, `file(path:)`, `branch(branchName:)`, `issue(iid:)`, `module(path:)` all return `null` for an unknown key (no error). | each probed with a bogus value |

## 2. What the frozen image holds

Single repository, single platform (`INSO-World/Binocular`, `github.com` only).

| Collection | `count` | Notes |
|---|---|---|
| commits | 5094 | all `webUrl` under `github.com/INSO-World/Binocular` |
| files | 4137 | |
| modules | 1389 | only `id`/`path`/`subModules` carry data — see §6.4 |
| branches | 65 | exactly one with `active: "true"` |
| users | 68 | git signatures |
| accounts | 58 | `platform` is `"GitHub"` for **all 58** |
| issues | 256 | 75 `OPEN`, 181 `CLOSED`; all `webUrl` on github.com |
| mergeRequests | 223 | 5 `OPEN`, 206 `MERGED`, 12 `CLOSED`; all github.com |
| notes | **0** | `milestones` also **0** |
| builds / baseBuilds | 1747 / 1747 | same ids, same order (see §6.3) |

Consequence: **every GitLab-specific claim is unverifiable on this image** (claims 6, 7-mechanism, 9, 10 of §5). All `gitlabName` / `gitlabWebUrl` / `gitlabAvatarUrl` on `User` are `null` (0 of 68 set).

`committers` returns the 68 git signature strings — the same set as `users{gitSignature}`, in an unsorted (non-alphabetical) order.

## 3. Schema map (from introspection)

### 3.1 Root `Query` fields

```
commits(page: Int, perPage: Int, since: Timestamp, until: Timestamp, sort: Sort): PaginatedCommit
commit(sha: String!): Commit
latestCommit(since: Timestamp, until: Timestamp): Commit
files(page: Int, perPage: Int, sort: Sort, paths: [String]): PaginatedFile
file(path: String!): File
modules(page: Int, perPage: Int): PaginatedModule
module(path: String!): Module
users(page: Int, perPage: Int): PaginatedUser
committers: [String]
baseBuilds(page: Int, perPage: Int): PaginatedBuild
builds(page: Int, perPage: Int, since: Timestamp, until: Timestamp, sort: Sort): PaginatedBuild
issues(page: Int, perPage: Int, since: Timestamp, until: Timestamp, sort: Sort): PaginatedIssue
issue(iid: Int!): Issue
branches(page: Int, perPage: Int, sort: Sort): PaginatedBranch
branch(branchName: String!): Branch
mergeRequests(page: Int, perPage: Int, since: Timestamp, until: Timestamp, sort: Sort): PaginatedmergeRequest
milestones(page: Int, perPage: Int, sort: Sort): Paginatedmilestone
notes(page: Int, perPage: Int, since: Timestamp, until: Timestamp, sort: Sort): PaginatedGitLabNote
accounts(page: Int, perPage: Int): PaginatedAccount
```

19 root fields. The 23 parity queries exercise 9 of them. **These 10 root fields exist and are not in the 23-query list:** `commit`, `latestCommit`, `file`, `modules`, `module`, `committers`, `baseBuilds`, `issue`, `branch`, `milestones`. (`latestCommit` is broken on this image — §6.1; `modules`/`module` are half-empty — §6.4.)

Every list field is wrapped in `{ data count page perPage }`.

### 3.2 Object types (verbatim from introspection, args included)

```
type Commit {
  sha: String!                     shortSha: String!
  message: String                  messageHeader: String
  signature: String                branch: String
  parents: [String]                date: Timestamp
  webUrl: String                   stats: Stats
  files(page: Int, perPage: Int, path: String): PaginatedFileInCommit
  file(path: String!): FileInCommit
  user: User                       builds: [Build]
  modules(page: Int, perPage: Int): PaginatedModuleInCommit
}
type Stats { additions: Int  deletions: Int }

type FileInCommit {           # a file as changed by one commit
  id: String!                 file: File
  lineCount: Int              stats: Stats
  hunks: [Hunk]               action: FileAction
  ownership: [Ownership]
}
enum FileAction { added | deleted | modified }
type Hunk { newStart: Int  newLines: Int  oldStart: Int  oldLines: Int  webUrl: String }
type Ownership { user: String!  ownedLines: Int!  hunks: [OwnershipHunk] }
type OwnershipHunk { originalCommit: String!  lines: [OwnershipHunkLines] }
type OwnershipHunkLines { from: Int!  to: Int! }

type File {
  id: String!                 path: String
  maxLength: Int              webUrl: String
  commits(page: Int, perPage: Int): PaginatedCommitInFile
  oldFileNames(page: Int, perPage: Int, branch: String!): PaginatedFileInFiles
}
type CommitInFile { id: String!  commit: Commit  ownership: [Ownership] }
type FileInFiles { oldFilePath: String!  hasThisNameFrom: String!  hasThisNameUntil: String }

type Branch {
  id: String!                 branch: String
  active: String              latestCommit: String
  tracksFileRenames: String   files(page: Int, perPage: Int): PaginatedFileInBranch
}
type FileInBranch { id: String!  file: File }

type User {
  id: String!                 gitSignature: String
  gitlabName: String          gitlabWebUrl: String    gitlabAvatarUrl: String
  commits(page: Int, perPage: Int): PaginatedCommit
  account: Account
}
type Account {
  id: String!                 platform: String
  login: String               name: String
  url: String                 avatarUrl: String
  issues(from: Timestamp, to: Timestamp): [Issue]
  user: User
}

type Issue {
  id: String!                 iid: String
  title: String               description: String
  state: String               webUrl: String
  createdAt: Timestamp        closedAt: Timestamp     updatedAt: Timestamp
  labels: [String]            creator: User
  author: Account             assignee: Account       assignees: [Account]
  commits(page: Int, perPage: Int, since: Timestamp, until: Timestamp): PaginatedCommit
  milestone: milestone        notes: [GitLabNote]
}
type mergeRequest {
  author: Account             assignee: Account       assignees: [Account]
  id: String                  iid: String             title: String
  webUrl: String              sourceBranch: String    targetBranch: String
  state: String               timeStats: time_stats
  createdAt: Timestamp        closedAt: Timestamp     updatedAt: Timestamp
  milestone: milestone        notes: [GitLabNote]
}
type time_stats { time_estimate: String  total_time_spent: String }
type milestone { id: String  iid: String  title: String  description: String  state: String
                 createdAt: Timestamp  updatedAt: Timestamp  dueDate: Timestamp
                 startDate: Timestamp  expired: String  webUrl: String }
type GitLabNote { author: Account  issue: Issue  mergeRequest: mergeRequest  body: String
                  createdAt: Timestamp  updatedAt: Timestamp  system: Boolean
                  resolvable: Boolean  confidential: Boolean  internal: Boolean }

type Build {
  id: String!                 beforeSha: String       status: BuildStatus
  user: String                userFullName: String    webUrl: String
  createdAt: Timestamp        updatedAt: Timestamp    startedAt: Timestamp
  finishedAt: Timestamp       committedAt: Timestamp  duration: Int
  coverage: String            stats: BuildStats       jobs: [Job]
  commit: Commit
}
enum BuildStatus { failed | errored | success | pending | running | cancelled | skipped
                   | created | started | queued | startup_failure }
type BuildStats { success: Int  failed: Int  running: Int  pending: Int  cancelled: Int }
type Job { id: Float!  name: String  status: JobStatus  stage: String
           webUrl: String  createdAt: Timestamp  finishedAt: Timestamp }
enum JobStatus { failed | failure | success | cancelled | skipped }

type Module {
  id: String!                 path: String
  files(page: Int, perPage: Int): PaginatedFile
  commits(page: Int, perPage: Int): PaginatedModuleInCommit
  subModules(page: Int, perPage: Int): PaginatedModule
}
type ModuleInCommit { id: String!  module: Module  commit: Commit  webUrl: String  stats: Stats }
```

Types named lower-case in the schema (`mergeRequest`, `milestone`, `time_stats`,
`PaginatedmergeRequest`, `Paginatedmilestone`) — keep the names if the rewrite mirrors the
introspection result.

## 4. One real sample per query

### 4.1 `commits` (R2 `commits.ts`)

```
{ commits(page:1,perPage:1,sort:"DESC"){count data{sha shortSha message messageHeader
  signature branch date webUrl stats{additions deletions} parents
  user{id gitSignature account{id platform login name url}} builds{id status jobs{id name stage}}
  files(count data{action lineCount stats{additions deletions} file{path} hunks{newStart newLines}}}}}
```
```json
{"commits":{"count":5094,"data":[{
  "sha":"6629a560a15f940cc06976dcf0033d74622854d8","shortSha":"6629a56",
  "message":"feat: add branch selection to temporal vulnerability metrics\n",
  "messageHeader":"feat: add branch selection to temporal vulnerability metrics",
  "signature":"belthazors <amarkasic@hotmail.com>",
  "branch":"feature/metric-visualization","date":"2026-10-07T15:18:52.000Z",
  "webUrl":"https://github.com/INSO-World/Binocular/commit/6629a560a15f940cc06976dcf0033d74622854d8",
  "stats":{"additions":932,"deletions":277},
  "parents":["22610a57d87e7c82258f067cb2df012607495cf4"],
  "user":{"id":"97661","gitSignature":"belthazors <amarkasic@hotmail.com>",
          "account":{"id":"5629","platform":"GitHub","login":"LukasJ0160","name":"LukasJ0160",
                     "url":"https://github.com/LukasJ0160"}},
  "builds":[],
  "files":{"count":42,"data":["… see §6.2: selecting FileInCommit.id makes every row null …"]}}]}}
```
`message` keeps the trailing newline; `messageHeader` is the first line without it.

### 4.2 `commits` → per-file rows (R2 `commitsFiles.ts`) — `id` must not be selected

```
{ commit(sha:"945935697466022f2ddf7b1ea4f8cf9587b12a18"){files(perPage:2){count data{
    action lineCount stats{additions deletions} file{path} hunks{newStart newLines oldStart oldLines webUrl}}}}}
```
```json
{"count":7,"data":[
 {"action":"added","lineCount":2,"stats":{"additions":2,"deletions":0},"file":{"path":".gitignore"},
  "hunks":[{"newStart":1,"newLines":2,"oldStart":0,"oldLines":0,
            "webUrl":"…/blob/9459356…/.gitignore#L2-2"}]},
 {"action":"added","lineCount":4,"stats":{"additions":4,"deletions":0},"file":{"path":"pupil.js"},
  "hunks":[{"newStart":1,"newLines":4,"oldStart":0,"oldLines":0,"webUrl":"…/pupil.js#L4-4"}]}]}
```

### 4.3 `files` / `file` (R2 `files.ts`)

```
{ files(page:1,perPage:2){count data{id path maxLength webUrl
      oldFileNames(page:1,perPage:3,branch:"feature/fixing-be-new"){count data{oldFilePath hasThisNameFrom hasThisNameUntil}}}}}
```
```json
{"count":4137,"data":[
 {"id":"27606","path":".babelrc","maxLength":null,
  "webUrl":"https://github.com/INSO-World/Binocular/blob/feature/fixing-be-new/.babelrc",
  "oldFileNames":{"count":0,"data":[]}},
 {"id":"111808","path":".binocularrc_ci","maxLength":null,
  "webUrl":"https://github.com/INSO-World/Binocular/blob/feature/fixing-be-new/.binocularrc_ci",
  "oldFileNames":{"count":0,"data":[]}}]}
```
`maxLength` is `null` in 100/100 sampled files. `webUrl` always uses the **active** branch, not `main`.

### 4.4 `branches` (R2 `branches.ts`)

```
{ branches(page:1,perPage:3){count data{id branch active latestCommit tracksFileRenames files{count}}}}
```
```json
{"count":65,"data":[
 {"id":"25922","branch":"develop","active":"false","latestCommit":"c4e9aa97eabd0d9f4e6ccc34d33ce40cb4651cab","tracksFileRenames":"false","files":{"count":0}},
 {"id":"25958","branch":"feature/349","active":"false","latestCommit":"6e8b76e45651f5c4d0d06c9e5a627019a18e35d6","tracksFileRenames":"false","files":{"count":0}},
 {"id":"25962","branch":"feature/350","active":"false","latestCommit":"080a83f604b473ea7ac891681594a7ff3246f5b5","tracksFileRenames":"false","files":{"count":0}}]}
```
`active`, `tracksFileRenames` are **strings** `"true"`/`"false"`, not booleans. `latestCommit` on a branch is a bare sha **string**, not a `Commit`.

### 4.5 `users` (R2 `users.ts`) and `accounts` (R3 `accounts.ts`)

```
{ users(page:1,perPage:3){count data{id gitSignature gitlabName gitlabWebUrl gitlabAvatarUrl
      account{id platform login name url avatarUrl} commits(page:1,perPage:1){count}}}}
```
```json
{"count":68,"data":[
 {"id":"26195","gitSignature":"Roman Decker <roman.decker@gmail.com>","gitlabName":null,
  "gitlabWebUrl":null,"gitlabAvatarUrl":null,
  "account":{"id":"3489","platform":"GitHub","login":"maerqin","name":"Marcin Boniecki",
             "url":"https://github.com/maerqin","avatarUrl":"https://avatars.githubusercontent.com/u/31846298?v=4"},
  "commits":{"count":null,"data":[]}},
 {"id":"48700","gitSignature":"Alexander Nemetz-Fiedler <alexander.nemetz-fiedler@outlook.com>",
  "account":null,"commits":{"count":null,"data":[]}}]}
```
```
{ accounts(page:1,perPage:2){count data{id platform login name url avatarUrl
      user{id gitSignature} issues{iid createdAt state author{login}}}}}
```
```json
{"count":58,"data":[
 {"id":"579","platform":"GitHub","login":"juliankotrba","name":"Julian Kotrba",
  "url":"https://github.com/juliankotrba","avatarUrl":"https://avatars.githubusercontent.com/u/…",
  "user":{"id":"48373","gitSignature":"Julian Kotrba <me@juliankotrba.xyz>"},
  "issues":[{"iid":"240","createdAt":"2024-05-06T11:11:41Z","state":"CLOSED","author":{"login":"uberroot4"}},
            {"iid":"75","createdAt":"2023-03-12T10:14:43Z","state":"CLOSED","author":{"login":"juliankotrba"}},
            {"iid":"75","createdAt":"2023-03-12T10:14:43Z","state":"CLOSED","author":{"login":"juliankotrba"}}]},
 {"id":"603","platform":"GitHub","login":"barca899","name":null,
  "url":"https://github.com/barca899","avatarUrl":"https://avatars.githubusercontent.com/u/…",
  "user":null,"issues":["…"]}]}
```
`account.issues` (R3 `accounts-issues.ts`) returns **duplicates** (iid `75` twice above: one entry per edge role), includes issues authored by *other* accounts (assignee edges), and honours `from`/`to` on `createdAt`.

There is **no** per-account merge-request list anywhere in the schema — `Account` exposes only `issues`. `mergeRequests` has no author/assignee argument. So R3's `accounts-merge-requests.ts` cannot map to a server-side filter on this surface.

### 4.6 `issues` (R3 `issues.ts`)

```
{ issues(page:1,perPage:1,sort:"DESC"){count data{id iid title state webUrl createdAt closedAt
    updatedAt labels creator{id gitSignature account{id login}} author{id platform login name url}
    assignee{login} assignees{login} commits{count} milestone{title} notes{body}}}}
```
```json
{"count":256,"data":[{
  "id":"1500626","iid":"479",
  "title":"✨ (New Backend) `binocular-backend-new/github`: move unit tests from package `unit` into the module's packages",
  "state":"OPEN","webUrl":"https://github.com/INSO-World/Binocular/issues/479",
  "createdAt":"2026-11-04T15:45:03Z","closedAt":null,"updatedAt":"2026-11-04T15:47:22Z",
  "labels":[],
  "creator":{"id":"26195","gitSignature":"Roman Decker <roman.decker@gmail.com>",
             "account":{"id":"3489","login":"maerqin"}},
  "author":{"id":"2559","platform":"GitHub","login":"uberroot4","name":"Manuel Stöger",
            "url":"https://github.com/uberroot4"},
  "assignee":null,"assignees":[],"commits":{"count":0},"milestone":null,"notes":[]}]}
```

### 4.7 `mergeRequests` (R3 `mergeRequests.ts`)

```json
{"count":223,"data":[{"id":"PR_kwDOCMNyhs8AAAABNXch1A","iid":"481","title":"Feature/438",
  "webUrl":"https://github.com/INSO-World/Binocular/pull/481",
  "sourceBranch":null,"targetBranch":null,"state":"OPEN",
  "createdAt":"2026-11-06T17:30:40Z","closedAt":null,"updatedAt":"2026-11-06T17:30:40Z",
  "timeStats":null,
  "author":{"id":"2559","platform":"GitHub","login":"uberroot4","name":"Manuel Stöger"},
  "assignee":null,"assignees":[],"milestone":null,"notes":[]}]}
```

### 4.8 `builds` (R4 `builds.ts`)

```json
{"count":1747,"data":[{
  "id":"1500926","beforeSha":null,"status":"failed",
  "user":"github-merge-queue[bot]","userFullName":"github-merge-queue[bot]",
  "webUrl":"https://github.com/INSO-World/Binocular/actions/runs/46436921465",
  "createdAt":"2026-11-30T14:15:24.000Z","updatedAt":"2026-11-30T14:18:36.000Z",
  "startedAt":"2026-11-30T14:15:24.000Z","finishedAt":"2026-11-30T14:18:35.000Z",
  "committedAt":"2026-04-16T11:46:54.000Z","duration":0,"coverage":null,
  "stats":{"success":null,"failed":1,"running":null,"pending":null,"cancelled":null},
  "jobs":[{"id":141911266858,"name":"github-merge-queue[bot]","stage":"failure","status":"failed",
           "webUrl":"…/job/141911266858","createdAt":"2026-11-30T14:15:24.000Z",
           "finishedAt":"2026-11-30T14:18:35.000Z"},
          {"id":141913358533,"name":"github-merge-queue[bot]","stage":"skipped","status":"skipped","…":{}}],
  "commit":{"sha":"1cb0fc78251fe0870ee3f1edda3b5b82d736e209","shortSha":"1cb0fc7","branch":"main"}}]}
```
`BuildStats` uses **`null` instead of `0`** for a zero count (120/120 sampled builds had at least one null). `duration` is an `Int` that can be `-1` or `0`; some builds carry absurd values (`34542590`). `coverage` and `beforeSha` are `null` in 120/120.

### 4.9 `notes`, `milestones`, `committers`, `modules`

```
{ notes(page:1,perPage:5){count data{body system author{login}}} }  →  {"count":0,"data":[]}
{ milestones(page:1,perPage:5){count} }                              →  {"count":0}
{ committers }                                                       →  68 signature strings, unsorted
{ modules(page:1,perPage:2){count data{id path files{count} subModules{count} commits{count}}}}
  → {"count":1389,"data":[{"id":"26264","path":".","files":{"count":0},"subModules":{"count":0},"commits":{"count":0}},
                          {"id":"26363","path":"./lib","files":{"count":0},"subModules":{"count":1},"commits":{"count":0}}]}
```
Module `path` values are dot-prefixed (`"."`, `"./lib"`, `"./binocular-frontend-new/src/…"`).

## 5. The 14 parity-rule claims, verified against the live endpoint

| # | Claim | Verdict | Decisive query / evidence |
|---|---|---|---|
| 1 | every `id` is an ArangoDB `_key` | **CONTRADICTED** (partly) | true for user/account/file/build/issue/branch/module ids; **false** for `mergeRequest.id` (GitHub node ids) and `Job.id` (a JSON number), and **`Commit` has no `id` at all** |
| 2 | `account.user` / `user.account` = best name-matched git user | **CONFIRMED**, plus a rule the claim misses: the two directions are **not inverses** | 19 of 68 users have an account; 18 of 58 accounts point at a user whose `.account` is a *different* account |
| 3 | `commit.branch` = first branch in reversed remote-branch order that reaches the commit | **CONFIRMED** | root commit `9459356` → `not-merged/94`; 100/100 sampled commits equal the highest-`_key` (equivalently alphabetically-last) containing branch per `git branch --contains` |
| 4 | added/deleted: line count that can be one more than git's; modified: `lineCount` 0 | **CONFIRMED for added, CONFIRMED for modified, CONTRADICTED for deleted** | added: `lineCount == additions == git+1` (7/7 files of `9459356`); deleted: `lineCount == 0` (352/352) while `deletions == git+1`; modified: `lineCount == 0` (4425-row sample, 0 exceptions) |
| 5 | GitHub `jobs.name` = actor login, `jobs.stage` = job conclusion | **CONFIRMED** | 254/254 jobs: `name == build.user`; `stage` ∈ `success\|failure\|skipped` = the GitHub conclusion, while `status` uses `success\|failed\|skipped` |
| 6 | GitLab account `platform` wrongly `"GitHub"` | **UNVERIFIABLE** | all 58 accounts are `platform:"GitHub"`; the image has no GitLab account to check |
| 7 | notes of a GitHub issue/PR always empty | **CONFIRMED as observed** (mechanism unverifiable) | `notes{count}` = 0 collection-wide; `issue.notes == []` in 256/256; `mergeRequest.notes == []` in 223/223 |
| 8 | merge-request `sourceBranch`/`targetBranch` null | **CONFIRMED** | both `null` in 223/223 merge requests |
| 9 | commits / closed issues of a GitLab MR empty | **UNVERIFIABLE — and the fields do not exist** | `type mergeRequest` has no `commits` and no `closedIssues`; the nearest live field is `Issue.commits`, which is **populated**: 66/256 issues, e.g. iid 232 → `count: 21` |
| 10 | `closedAt` of a GitLab issue from a system note or null | **UNVERIFIABLE** | no GitLab issues. For GitHub: `closedAt` non-null for 181/181 `CLOSED`, null for 75/75 `OPEN`, while the whole notes collection is empty — so those values cannot come from notes |
| 11 | a GitHub user who is not an assignable repo user → `login`/`name`/`url` null and collapsed into one account | **CONTRADICTED** | 21 distinct accounts have `name: null` but a **real, distinct** `login`/`url`/`id` (`belthazors` 1545, `Markus99at` 4093, `barca899` 603, …); 0 accounts have a null `login`, `url` or `avatarUrl` |
| 12 | `branch.tracksFileRenames` / `file.oldFileNames` depend on `.binocularrc` `fileRenameBranches`; with none set | **CONFIRMED as observed** | `tracksFileRenames == "false"` for 65/65 branches; `oldFileNames{count} == 0` for 100/100 sampled files (queried with `branch:"main"` and `branch:"feature/fixing-be-new"`); `branch.files{count} == 0` for 65/65 branches |
| 13 | `branch.active` is the operator's checked-out branch; is there a default branch? | **CONFIRMED (one active), and there is NO default-branch concept** | exactly 1 of 65 branches has `active:"true"` (`feature/fixing-be-new`, id 26030); `main` and `develop` are `false`; `Branch` has no `default`/`isDefault` field — but `File.webUrl` is built with the active branch in 60/60 sampled files |
| 14 | commits carry builds (`getCommitsWithBuilds`) | **CONFIRMED** | 32/160 sampled commits had a non-empty `builds` list, the rest `[]` (never `null`); nested builds carry `jobs` but `stats: null` (see §6.3) |

### 5.1 Claim 1 in detail — the actual `id` formats

| Field | Format | Examples (live) |
|---|---|---|
| `User.id` | numeric string (`_key`) | `26195`, `48373`, `97661`, `544424` |
| `Account.id` | numeric string (`_key`) | `579`, `603`, `2559`, `5629`, `1499422` |
| `File.id` | numeric string (`_key`) | `27606`, `48113`, `220965`, `26225` |
| `Build.id` | numeric string (`_key`) | `284115`, `277776`, `1500926`, `1500990` |
| `Issue.id` | numeric string (`_key`) | `1663`, `3279`, `1500626` |
| `Branch.id` | numeric string (`_key`) | `25922` (develop), `26030` (active), `26042` (main), `26185` (not-merged/94) |
| `Module.id` | numeric string (`_key`) | `26264`, `26363`, `524830` |
| `Commit.id` | **does not exist** | `Cannot query field "id" on type "Commit"` — identity is `Commit.sha` / `shortSha` |
| `mergeRequest.id` | **GitHub node id, not a `_key`** | `PR_kwDOCMNyhs8AAAABNXch1A` (new format), `MDExOlB1bGxSZXF1ZXN0NjE4MzcyNTIw` (base64 `PullRequest/<id>`, 12 of 223 old ones) |
| `Job.id` | **`Float!`, a bare JSON number** | `141911266858`, `69069257636` |
| `FileInCommit.id` | declared `String!`, **resolves to `null`** | §6.2 |
| `CommitInFile.id` | declared `String!`, **resolves to `null`** | §6.2 |
| `milestone.id`, `FileInBranch.id`, `ModuleInCommit.id` | no rows in the image | unverifiable |
| `Issue.iid` | **string** (`"479"`, `"232"`) while `issue(iid: Int!)` takes an `Int` | note the asymmetry |

Ascending-`_key` order is what the API returns for `users` and `accounts`, so insertion order is preserved for those two; `branches` and `commits` are not in `_key` order.

### 5.2 Claim 2 in detail — the user↔account match is fuzzy and one-way per direction

Matched pairs are often plainly wrong, which is exactly what a best-name-match heuristic predicts:

```
user "Roman Decker <roman.decker@gmail.com>"        -> account maerqin / "Marcin Boniecki"
user "Michael Thurner <Michael.Thurner@dr-thurner.org>" -> account philipwienerroither / "Philip Wienerroither"
user "Thomas Moerbauer <tmoer93@gmail.com>"         -> account Sebastian-Schuch / "sebi"
user "Sebastian Watzinger <se.watzinger@gmail.com>" -> account bastianferch / "Bastian Ferch"
user "Marc Brexner <gewerbe@brexner.com>"           -> account Martin-Network / "Martin Weber"
user "schoeberlt <tamas@schoeberl.pro>"             -> account Achmed-Dok / "Achmed Dokayev"
user "belthazors <amarkasic@hotmail.com>"           -> account LukasJ0160 / "LukasJ0160"
```
And the directions disagree (18 cases):
```
account 579  juliankotrba -> user 48373 "Julian Kotrba <me@juliankotrba.xyz>"
             …whose user.account is 5475 jnshr / "Jan"
account 631  cristianMeAC "Cristian Avram" -> user 118312 "Christian Gröchenig <…>"
             …whose user.account is 1253 Grochni
account 911  AM307 "André Mategka" -> user 75013 "Thomas Moerbauer <…>"
             …whose user.account is 3891 Sebastian-Schuch
```
Counts: users with `account` 19/68; accounts with `user` 37/58; users whose `account.user` is themselves 19/19; accounts whose `user.account` is themselves 19/37. A rewrite must therefore run the matcher **independently from each side**, not derive one from the other. `User.gitSignature` is the join key the frontend can rely on; `User.gitlabName/gitlabWebUrl/gitlabAvatarUrl` are `null` in 68/68.

### 5.3 Claim 3 in detail

`Commit.branch` is a single `String` (never a list) and was non-null in 120/120 and 100/100 sampled commits. Ranking test (endpoint vs the local clone of the same repository, `git branch -a --contains <sha>`, restricted to the 65 branches the API knows):

| commit | API `branch` | containing branches known to the API | highest-`_key` container | alphabetically-last container |
|---|---|---|---|---|
| `9459356` (Initial commit, 2016) | `not-merged/94` | 69 | `not-merged/94` (26185) | `not-merged/94` |
| `28a9936` (a second root commit) | `feature/fixing-be-new` | 5 | `feature/fixing-be-new` (26030) | same |
| `1cb0fc7` (main tip) | `main` | 3 | `main` (26042) | same |
| `9776e27` (develop commit merged to main) | `main` | 10 | `main` (26042) | same |
| `b34ddbe` | `not-merged/260` | 39 | `not-merged/260` (26097) | same |
| `6629a56` (feature tip) | `feature/metric-visualization` | 1 | same | same |

Over 100 sampled commits: 100/100 match "highest `_key`", 100/100 match "alphabetically last"; the two readings never disagreed on this data, so the image cannot distinguish *reversed `_key` order* from *reversed name order*. It **can** rule out "reversed insertion order": the API's own `branches` order ends with `feature/345` (id 25954), which the rule would then have picked for the root commit, and it did not.

Practical consequence: for a commit reachable from several branches the answer is the **last** one, so `main` loses to any `not-merged/*` branch that contains the commit.

### 5.4 Claim 4 in detail — the "+1 vs git", checked against real git

Cross-check method (named, because it is not the endpoint): `/Users/manuel/Repository/Binocular` is a clone of the same repository, and the commits the endpoint serves exist in it (`git cat-file -t 945935697466022f2ddf7b1ea4f8cf9587b12a18` → `commit`). Compared with `git show --no-renames --numstat` and the raw `@@` hunk headers.

Commit `9459356` — 7 added files, every one ends with a newline (`0x0a`):

| file | git additions | endpoint `stats.additions` | endpoint `lineCount` | endpoint hunk |
|---|---|---|---|---|
| `.gitignore` | 1 | 2 | 2 | `newStart 1, newLines 2` |
| `pupil.js` | 3 | 4 | 4 | `1, 4` |
| `package.json` | 18 | 19 | 19 | `1, 19` |
| `.nvmrc` | 1 | 2 | 2 | `1, 2` |
| `.jscsrc` | 79 | 80 | 80 | `1, 80` |
| `.jshintrc` | 76 | 77 | 77 | `1, 77` |
| `.editorconfig` | 12 | 13 | 13 | `1, 13` |

Commit totals: git 187/0, endpoint 197/0. **Every added file is git + 1**, and `lineCount` equals that inflated number.

Commit `22610a5` (deleted side, git run with `--no-renames` because the endpoint does no rename detection): git `Connection.js 0/112`, `Model.js 0/265`; endpoint `0/113` and `0/266` — also **+1** — but `lineCount: 0` for both. Across 4425 sampled per-file rows: `action == deleted` → `lineCount == 0` in 352/352 (never a line count); `action == added` → `lineCount == stats.additions` in 1171/1171; `action == modified` → `lineCount == 0` in 4425/4425 rows with no exception.

Modified-file stats are *not* systematically +1: commit `58560c4` `package-lock.json` = endpoint `0/-28` vs git `0/28` (exact), `c0a4c9a` = `+16/-19` vs git `16/19` (exact), but `retrieveVulnerabilityInfo.js` = endpoint `+22/-25` vs git `21/24` (+1 both sides). The invariant that always held: `stats.additions == Σ hunks.newLines`, `stats.deletions == Σ hunks.oldLines`, and `Commit.stats == Σ` of its files' stats (exact on every commit whose file list was not truncated).

Other hunk shapes worth copying exactly:
- A deleted file's hunk is `{newStart: 0, newLines: 0, oldStart: 0, oldLines: N}` — `oldStart` is `0`, where git writes `1`.
- `Hunk.webUrl` is **`#L<newLines>-<newLines + oldLines>`** — line *counts* used as line *numbers*, not positions. Verified on 651 hunks: `new(15,2) old(15,2)` → `#L2-4`; `new(123,5) old(127,0)` → `#L5-5`; `new(6,0) old(7,1)` → `#L0-1`; added `new(1,50) old(0,0)` → `#L50-50`; deleted `new(0,0) old(0,8)` → `#L0-8`.
- `FileInCommit.ownership` and `CommitInFile.ownership` were `[]` in every sampled row (all 3 per-file rows of `6629a56`, all 3 `CommitInFile` rows of `README.md`).
- `commit.files(path: "…")` filters to one path; `commit.file(path: "…")` returns a `FileInCommit` whose `action`, `stats` and `ownership` are **`null`** while `lineCount` is set:
  `{ "lineCount": 4, "action": null, "stats": null, "ownership": null, "file": { "path": "pupil.js", "id": "26225" } }`.

### 5.5 Claim 12 in detail

`File.oldFileNames` **requires** a branch argument: `oldFileNames(page, perPage, branch: String!)`. Omitting it is a validation error (`Field "oldFileNames" argument "branch" of type "String!" is required but not provided`), so a rewrite must not make it optional. With no `fileRenameBranches` configured, the live answers are: `tracksFileRenames == "false"` (65/65), `oldFileNames{count} == 0` (100/100 files, both `branch:"main"` and the active branch), `branch.files{count} == 0` (65/65).

## 6. Other live behaviours a parity test will hit

### 6.1 `latestCommit` is broken on this image
```
{ latestCommit { sha } }            → {"errors":[{"message":"illegal document identifier"}], "data":{"latestCommit":null}}
{ latestCommit(since:"2026-01-01T00:00:00.000Z"){sha} } → same error
```
Any R2 `getDateOfLastCommit` equivalent that goes through `latestCommit` currently gets `null` plus an error entry. The working equivalent is `commits(sort:"DESC", perPage:1){data{date}}` (and `sort:"ASC"` for the first commit).

### 6.2 Two declared-non-null ids resolve to `null`, poisoning whole rows
Requesting `FileInCommit.id` (in `commit.files{…}`) or `CommitInFile.id` (in `file.commits{…}`) yields
`"Cannot return null for non-nullable field FileInCommit.id."` and `data: [null, null, …]` for **every** row of that list — reproduced on two different commits and on `README.md` (142 commits). So the legacy answer for such a query is "an error plus a list of nulls", not "rows with ids". A rewrite that returns a real id there is *not* parity: it changes both the payload and the error list.

### 6.3 `builds` vs `baseBuilds`, and `stats` inside `commit.builds`
`baseBuilds` returns the same ids in the same order as `builds` (no `sort` argument), with `jobs` and `commit` resolving normally, but **`stats` is always `null`**:
```
builds(page:40,perPage:10)[0]     → {"id":"282084","stats":{"success":1,"failed":null},"jobs":1}
baseBuilds(page:40,perPage:10)[0] → {"id":"282084","stats":null,"jobs":1}
```
The same asymmetry appears inside a commit: `commit.builds[].stats` was `null` in every sampled nested build, while the same build id from the root `builds` query carried `{"success":null,"failed":1,…}`. Claim 14's shape therefore is: nested builds carry `id`, `status`, `user`, `duration`, `webUrl`, `createdAt` and a populated `jobs` array, but `stats: null`.

### 6.4 Module and branch projections are empty
`Module.files{count}` and `Module.commits{count}` were `0` in 200/200 sampled modules and `Commit.modules{count}` was `0` in 3/3 sampled commits, so `modules`/`module`/`commit.modules` answer with paths and empty children only. `Branch.files{count}` is `0` for all 65 branches. `User.commits` is `{"count":null,"data":[]}` for all 68 users — a **null** count, not `0`.

### 6.5 `account.issues` duplicates and mixed roles
485 issue rows over 57 accounts, of which 167 are duplicates (same issue once per edge role); 423 of 485 have `author.login == account.login`, 62 do not (assignee-only edges). `account.issues(from,to)` filters on `createdAt` (verified: `juliankotrba` all 9 → 5 with `from=2020-01-01&to=2024-01-01`, 0 with `from=2026-01-01`).

## 7. Claims the frozen image cannot settle

Everything GitLab-specific: `platform` mislabelling (6), notes as the source of `closedAt` (10), GitLab MR commits/closed issues (9), and the *mechanism* behind notes being empty (7). The image is one GitHub repository with zero note and zero milestone documents. Parity for those needs a GitLab-bearing image, or they must be declared out of scope; the Product Owner declared them out of the parity scope on 2026-12-02 ([`vision.md`](../project/vision.md), constraint C4).

## 8. Raw captures

Probe scripts and their JSON outputs used for this document lived in
`/Users/manuel/.cache/opencode/tmp/parity/` on 2026-12-02 (`schema_full.txt` is the full
introspection dump; `stats_probe2.py`, `branch_probe.py`, `jobs_probe.py`,
`probe_branchrule2.py`, `probe_stats2.py`, `users_accounts.py`, `issue_accounts.py`,
`mr_probe.py` generated the sample-size numbers quoted above). The cache is outside the
repository and can disappear; the tables above hold every number a decision rests on.
