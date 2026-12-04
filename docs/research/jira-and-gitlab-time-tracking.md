# GitLab time tracking and Jira: what they provide as data

Researched 2026-11-19 for the gaps TU3, PM1, PM2, TL4, TL1 and "Visibility per Source" in [`data-needs.md`](../architecture/data-needs.md). The use cases are in [`use-cases.md`](../architecture/use-cases.md). The words are the glossary [`CONTEXT.md`](../../CONTEXT.md). GitHub and GitLab entities that this file does not touch stay in [`provider-entity-catalog.md`](./provider-entity-catalog.md); this file replaces that catalog's section 3 ("Jira parallel", UNVERIFIED) with the verified content below.
Legend as in the catalog: **[D]** stated in docs (URL given), **[T]** tested live and unauthenticated on 2026-11-19 (probe ids in the Probe log), **(inf)** inference, **UNVERIFIED** docs silent or not checked. Jira Cloud means REST API v3. Jira Data Center means the self-hosted Jira with REST API v2; the reference read is Jira 9.12.0, and [T] j1 shows that issues.apache.org runs Jira 10.3.26.

URL shorthands (every [D] cites one of these): GL-TT `https://docs.gitlab.com/user/project/time_tracking/`; GL-I `https://docs.gitlab.com/api/issues/`; GL-MR `https://docs.gitlab.com/api/merge_requests/`; GL-GQL `https://docs.gitlab.com/api/graphql/`; GL-O, GL-Q, GL-M, GL-E = `https://docs.gitlab.com/api/graphql/reference/` plus `objects/`, `queries/`, `mutations/`, `enums/`; GL-RL `https://docs.gitlab.com/user/gitlab_com/rate_limits/`; GL-JI `https://docs.gitlab.com/integration/jira/issues/`; GL-JD `https://docs.gitlab.com/integration/jira/development_panel/`; GL-JC `https://docs.gitlab.com/integration/jira/connect-app/`; JC-OAS `https://dac-static.atlassian.com/cloud/jira/platform/swagger-v3.v3.json` (official OpenAPI file of Jira Cloud v3); JC-SW `https://dac-static.atlassian.com/cloud/jira/software/swagger.v3.json` (official OpenAPI file of the Jira Software Cloud API); JC-RL `https://developer.atlassian.com/cloud/jira/platform/rate-limiting/`; JC-BA `https://developer.atlassian.com/cloud/jira/platform/basic-auth-for-rest-apis/`; JC-JQL `https://support.atlassian.com/jira-software-cloud/docs/jql-fields/`; JC-SEC `https://support.atlassian.com/jira-cloud-administration/docs/configure-issue-security-schemes/`; JC-PRIV `https://developer.atlassian.com/cloud/jira/platform/user-privacy-developer-guide/`; JDC `https://docs.atlassian.com/software/jira/docs/api/REST/9.12.0/`; JDC-AG `https://docs.atlassian.com/jira-software/REST/9.12.0/`; JDC-PAT `https://confluence.atlassian.com/enterprise/using-personal-access-tokens-1026032365.html`.

## Summary

- GitLab holds logged time per person: the catalog's claim that GitLab "simply lacks" effort data is wrong. GitLab GraphQL returns each time log with user, `spentAt`, `timeSpent` in seconds and `summary`; [T] g2 read 364 time logs of a public project anonymously on gitlab.com. The GitLab REST API returns only totals ([T] g5: 404 on a per-entry route).
- GitLab time logs have an id but no created or updated timestamp field. A user can delete a single time log, so a deletion shows only as absence. Proposal: the GitLab adapter reads every time log of the Index window in each full Indexing Run and records a deletion as an Observed fact.
- Jira worklogs hold author, `started`, `created`, `updated`, `updateAuthor`, `timeSpentSeconds` and a comment, on Jira Cloud and on Jira Data Center. Jira reports edits through `updated` and deletions through `GET /worklog/deleted`, so `core` can read incrementally. [T] j8: worklogs written by a bot Account (`githubbot`) exist, so the hours of an Account are not always human effort.
- The issue changelog of Jira carries the author and the timestamp of each field change. Proposal: each changelog item becomes a Reported fact, which closes the Time gap of PM1 and TL4 for Jira.
- Sprint, board, epic and version (release) of Jira come from the Jira Software API, which needs authentication ([T] j7 and c4: 401 anonymously). Boards and components answer no use case; Proposal: leave them out.
- Jira has a third Account namespace: `accountId` on Jira Cloud, `name` and `key` on Jira Data Center. The email address is null whenever the user hides it. No API joins the identities across Provider instances.
- Proposal: the best marker of the pair (customer Jira ticket, internal GitLab Issue) is a Jira remote issue link whose `object.url` is the web URL of the GitLab Issue, with the Jira issue key in the GitLab Issue title or description as the fallback Mention. Undecided: the marker, until the team names the synchronisation tool (goal G18).
- A token reads what its own user may see. Issue security levels, project roles and worklog visibility in Jira hide items silently, so the Run summary cannot count them as skipped. Proposal: the visibility per Source is a property that the operator declares per Source.

## A. GitLab time tracking

### A.1 Data and objects

| Element | What GitLab holds | Where | Source |
|---|---|---|---|
| Time estimate | One estimate per item; a new `/estimate` overwrites the previous value. | Issues, merge requests, epics, tasks | [D] GL-TT |
| Time spent (total) | Sum of the entries; the total "cannot exceed 4 years"; entries that would take the total below 0 minutes are ignored. | Issues, merge requests, epics, tasks | [D] GL-TT |
| Time log entry | Amount, optional date ("If empty, uses current time"), optional summary; a negative amount subtracts time; a future date logs no time. | Issues, merge requests, epics, tasks | [D] GL-TT |
| Object support | Epics need "the new look for epics" (17.5, generally available 18.1); tasks since 17.0; GitLab merge requests need the Developer role to set an estimate. | Epics, tasks, merge requests | [D] GL-TT |
| Quick actions | `/estimate 1mo 2w 3d 4h 5m`, `/remove_estimate`, `/spend 1h 2021-01-31`, `/remove_time_spent`; a commit message can log time with a marker such as `@1mo2d3h15m` after an issue reference. | Issue, Change Request, Note, commit message | [D] GL-TT |
| Units | 1 month = 4 weeks (160 h), 1 week = 5 days (40 h), 1 day = 8 h, 1 hour = 60 m. An administrator of a self-managed instance can limit the display to hours. | All objects | [D] GL-TT |
| Tier | Free, Premium and Ultimate; GitLab.com, GitLab Self-Managed and GitLab Dedicated. The global report at `/-/timelogs` is an Experiment, off by default on Self-Managed (feature flag `global_time_tracking_report`) and absent on Dedicated. | All | [D] GL-TT |

### A.2 APIs

| Question | Answer | Source |
|---|---|---|
| Does REST return individual time entries? | No. REST has `POST .../time_estimate`, `POST .../reset_time_estimate`, `POST .../add_spent_time` (parameters `duration`, `summary`), `POST .../reset_spent_time` and `GET .../time_stats` under `/projects/:id/issues/:issue_iid/` and `/projects/:id/merge_requests/:merge_request_iid/`; the responses hold `time_estimate`, `total_time_spent` in seconds and their `human_*` strings. The pages describe no per-entry endpoint. The issue and the merge request objects embed the same four values as `time_stats`. | [D] GL-I, GL-MR; [T] g1, g4, g6 (200), g5 (404 on `/issues/1362/timelogs`) |
| Does GraphQL return individual time entries? | Yes. The type `Timelog` has `id`, `issue`, `mergeRequest`, `note` (where the quick action ran), `project`, `spentAt`, `summary`, `timeSpent` (seconds), `user`, `userPermissions`. The connection adds `count` and `totalSpentTime`. Work items (epics, tasks) use the type `WorkItemTimelog` with the same fields except `issue`, `mergeRequest` and `project`. | [D] GL-O |
| Where does a Provider read time logs? | `Query.timelogs`, `Issue.timelogs`, `MergeRequest.timelogs`, `Project.timelogs`, `Group.timelogs` (issues and merge requests of subgroups included) and `User.timelogs`. Arguments: `startDate`, `endDate`, `startTime`, `endTime`, `projectId`, `groupId`, `username`, `sort`. | [D] GL-Q, GL-O |
| Can a reader filter by change time? | No field `createdAt` or `updatedAt` exists on `Timelog`, although `TimelogSort` offers `CREATED_ASC`, `UPDATED_ASC` and four more values. The dates filter the logged date; which timestamp `startTime` and `endTime` filter is UNVERIFIED. | [D] GL-E, GL-O |
| Who can read time logs? | The docs say only "timelogs visible to the current user". [T] g2: an anonymous request read 3 time logs, with usernames, of the public project 278964 on gitlab.com. Per-role rules for private projects: UNVERIFIED. | [D] GL-Q; [T] g2 |
| Can a time log be edited or deleted? | Delete: a user deletes one entry in the time tracking report or with the mutation `timelogDelete`, when the user authored the entry or holds the Maintainer or Owner role; `timelogCreate` takes `issuableId`, `spentAt`, `summary`, `timeSpent`. No update mutation exists in the mutations list. REST `reset_spent_time` and the quick action `/remove_time_spent` reset the total to 0; whether they delete the entries: UNVERIFIED. How a negative `/spend` is stored (own entry or reduction): UNVERIFIED. | [D] GL-TT, GL-M, GL-I |
| Pagination | GraphQL connections return at most 100 nodes per page; the query complexity limit is 200 unauthenticated and 250 authenticated. The REST issue list returns 20 per page by default. | [D] GL-GQL, GL-I |
| Rate limits | gitlab.com today: 500 requests per minute per IP for unauthenticated traffic and 2,000 per minute per user for authenticated API traffic; [T] g1 sent `RateLimit-Limit: 500`. GitLab announces tier-aware limits (unauthenticated 60 per hour per IP; Free 5,000 per hour per user) that "are proposed and are not in effect yet". Self-managed instances set their own limits. | [D] GL-RL; [T] g1 |

Consequences for the append-only Fact log (Proposal): a `Timelog` id is stable (`gid://gitlab/Timelog/5`), so `core` records one Reported fact per time log id with `spentAt` as the provider timestamp. The Provider gives no timestamp of recording, so an incremental Indexing Run cannot detect new entries with an old `spentAt`; a full Indexing Run re-reads all time logs of the Index window and records each missing id as an Observed fact of deletion. The cost is small: the 364 time logs of project 278964 take 4 requests of 100 nodes.

### A.3 GitHub

The catalog says GitHub "simply lacks" effort data. No GitHub page that this research read documents a time tracking object: the page on number fields of GitHub Projects mentions no estimate, story points or logged time [D] `https://docs.github.com/en/issues/planning-and-tracking-with-projects/understanding-fields/about-text-and-number-fields`. Absence in the REST docs is UNVERIFIED because this research did not read the REST index. A web search found only community threads that say GitHub has no native time tracking, for example `https://github.com/orgs/community/discussions/68980`; community threads are not primary sources. Proposal: the catalog states "no native time tracking found in the pages read; a Project can hold estimates in custom number fields" until the REST index is read.

## B. Jira

### B.1 Reading issues

| Topic | Jira Cloud (REST v3) | Jira Data Center (REST v2) | Source |
|---|---|---|---|
| Search | `GET` and `POST /rest/api/3/search/jql`; pagination by `nextPageToken` (token expires after 7 days); the JQL must be bounded (`order by key` alone is rejected); `maxResults` up to 5,000 and only when requesting `id` or `key`; default `fields` is `id` only; `reconcileIssues` (at most 50 ids) gives read-after-write consistency. `GET /rest/api/3/search` (with `startAt`) is marked "currently being removed" (CHANGE-2046). | `GET` and `POST /rest/api/2/search` with `startAt`, `maxResults`, `total`; default fields are the navigable fields; `expand=changelog` works. | [D] JC-OAS; JDC |
| Issue fields | Fields include assignee, reporter, `fixVersions`, `components`, `issuelinks`, `timetracking`, `worklog`, `status`, `issuetype`; `expand` accepts `changelog`, `names`, `schema`, `renderedFields`, `transitions`. | Same field names; the user objects carry `name` and `key`. | [D] JC-OAS; JDC; [T] j3, c2 |
| Changelog | `GET /rest/api/3/issue/{key}/changelog` (paged with `startAt`, `maxResults`), `POST /rest/api/3/issue/{key}/changelog/list`, `POST /rest/api/3/changelog/bulkfetch` (up to 1,000 issues and 10 field ids). A `Changelog` holds `id`, `author`, `created`, `items`; an item holds `field`, `fieldId`, `fieldtype`, `from`, `fromString`, `to`, `toString`. | The 9.12 reference documents `expand=changelog`; this research found no separate changelog route in it. [T] j3: `expand=changelog` returned 15 histories for one issue. | [D] JC-OAS; JDC; [T] j3 |
| Comments | `GET /rest/api/3/issue/{key}/comment` (paged); a comment with a visibility restriction appears only for the group or role that the restriction names. | `/rest/api/2/issue/{key}/comment` (route not read: UNVERIFIED) | [D] JC-OAS |
| Time tracking fields | `timetracking` holds `originalEstimate`, `remainingEstimate`, `timeSpent` and the same three as `...Seconds`. Time tracking must be enabled in the Jira instance, otherwise worklog operations return an error. | Same object; [T] j4 returned `timeSpentSeconds` 7800 for one issue. | [D] JC-OAS; [T] j4 |
| Issue links | `issuelinks` of an issue hold `type` plus `inwardIssue` or `outwardIssue`; `GET /rest/api/3/issueLinkType` lists the types; administrators add types. [T] c3: ecosystem.atlassian.net lists 18 types, among them Blocks, Cause, Cloners, Depends, Duplicate, Epic, Follows, Part, Preceded By, Reference, Relate, Split. | `/rest/api/2/issueLink` and `/rest/api/2/issueLinkType` exist. [T] j5: 401 anonymously on the Apache instance. | [D] JC-OAS; JDC; [T] c3, j5 |
| Remote links | `GET /rest/api/3/issue/{key}/remotelink` returns `id`, `globalId` ("the ID of the item on the remote system"), `relationship`, `application`, `object` (`url`, `title`, `summary`, `status`, `icon`). | `GET /rest/api/2/issue/{key}/remotelink` with a `globalId` filter. | [D] JC-OAS; JDC |
| Versions (fixVersion) | `GET /rest/api/3/project/{key}/versions` (not paginated), `.../version` (paginated); a version holds `name`, `startDate`, `releaseDate`, `released`, `archived`, `overdue`, `driver`. | `/rest/api/2/version/{id}` (list route not read: UNVERIFIED) | [D] JC-OAS; JDC |
| Components | `GET /rest/api/3/project/{key}/components`; a component holds `name`, `lead`, `assigneeType`. | `/rest/api/2/component/{id}`, `/component/page` | [D] JC-OAS; JDC |
| Statuses and issue types | `GET /rest/api/3/status`, `/statuscategory`, `/issuetype`, `/project/{key}/statuses`. | Not read: UNVERIFIED | [D] JC-OAS |
| Attachments and watchers | `GET /rest/api/3/attachment/{id}` (metadata), `GET /rest/api/3/issue/{key}/watchers` (details of other users need the "View voters and watchers" permission). No use case needs either. | Not read: UNVERIFIED | [D] JC-OAS |

### B.2 Worklogs

| Question | Answer | Source |
|---|---|---|
| Fields | `id`, `issueId`, `author`, `updateAuthor`, `started`, `created`, `updated`, `timeSpent`, `timeSpentSeconds`, `comment` (Atlassian Document Format on Cloud), `visibility`, `properties`. [T] j8 shows the same fields on Jira Data Center, with `author` as `name` and `key`. | [D] JC-OAS; JDC; [T] j8 |
| Read per issue | `GET /issue/{key}/worklog` (paged by `startAt`, `maxResults`, ordered by created time). Per author: the field `author` of each worklog. The JQL fields `worklogDate` and `worklogComment` exist; JQL searches only the most recent 1,000 worklogs of an issue. A JQL field `worklogAuthor`: UNVERIFIED (not found on the JQL fields page). | [D] JC-OAS, JC-JQL |
| Read incrementally | `GET /worklog/updated?since=<ms>` and `GET /worklog/deleted?since=<ms>` return ids with timestamps, at most 1,000 per page, oldest first, and omit the last minute before the request; `POST /worklog/list` resolves up to 1,000 ids. Jira Data Center 9.12 documents the same three routes under `/rest/api/2/`. [T] c5 and j6: 401 anonymously. | [D] JC-OAS; JDC; [T] c5, j6 |
| Edit and delete | `PUT` needs "Edit all worklogs" or "Edit own worklogs"; `DELETE` needs "Delete all worklogs" or "Delete own worklogs". Jira reports an edit through `updated` and `updateAuthor`, and a deletion through `/worklog/deleted`. Whether Jira keeps the previous values of an edited worklog: UNVERIFIED. | [D] JC-OAS |
| Visibility | A worklog restricted to a group or role is returned only to members; `/worklog/updated` returns "worklogs ... only where ... Viewable by All Users" or the caller holds the group or role. | [D] JC-OAS |
| Origin of entries | A GitLab commit with a Jira Smart Commit (`KEY-123 #time 2d 5h`) logs time against the Jira issue; the GitLab user and the Jira user need the same email address or username. [T] j8: 13 worklogs of 10 minutes each on one issue, authored by the bot `githubbot`. | [D] GL-JD; [T] j8 |

### B.3 Agile (sprints, boards, epics)

| Element | API and fields | Source |
|---|---|---|
| Board | `GET /rest/agile/1.0/board`, `/board/{id}`, `/board/{id}/configuration`; a board has `id`, `name`, `type` (scrum or kanban), `location`. [T] j7 and c4: 401 anonymously on both instances. | [D] JC-SW, JDC-AG; [T] j7, c4 |
| Sprint | `GET /rest/agile/1.0/board/{id}/sprint?state=future,active,closed` and `/sprint/{id}`; fields `id`, `name`, `state`, `startDate`, `endDate`, `completeDate`, `createdDate`, `originBoardId`, `goal`. `GET /sprint/{id}/issue` lists the issues; the returned issues carry the Agile fields `sprint`, `closedSprints`, `flagged`, `epic`. Jira Cloud also offers token-paginated routes under `/rest/software/1.0/`. | [D] JC-SW, JDC-AG |
| Epic | `GET /rest/agile/1.0/epic/{key}` and `/epic/{key}/issue`; `GET /board/{id}/epic`. The epic route "does not work for epics in next-gen projects". | [D] JC-SW |
| Sprint history | Whether the changelog records each move of an issue between sprints: UNVERIFIED. | none |

### B.4 Users, authentication, limits

| Topic | Jira Cloud | Jira Data Center | Source |
|---|---|---|---|
| Identity | `accountId` "uniquely identifies a user across all Atlassian products"; `accountType` takes the values `atlassian` and `app` among others (the schema text is cut off in the OpenAPI file); `displayName` "may return an alternative value" and `emailAddress` "may be returned as null" under the privacy settings of the user; `GET /user/email` works only for apps that Atlassian approved. [T] c2: an anonymous read shows `accountId` and `displayName`, no `emailAddress`. | `name` and `key` (for example `JIRAUSER10100`); no `accountId` in the 9.12 reference. [T] j4: an anonymous read shows `name`, `key`, `displayName`, no `emailAddress`. | [D] JC-OAS, JC-PRIV, JDC; [T] c2, j4 |
| Authentication | Basic with the account email and an API token (the page calls Basic "not as secure" and recommends OAuth 2.0 3LO for apps); expiry of API tokens: not stated on that page. | Personal access token as `Authorization: Bearer`, since Jira 8.14; the token inherits the permissions of its creator; expiry optional, 365 days maximum by default; 10 tokens per user by default. Basic and OAuth 1.0a also work. | [D] JC-BA, JDC-PAT, JDC-AG |
| Rate limits | Points-based hourly quotas (65,000 points per hour in the global pool) and burst limits (GET 100 per second per tenant per endpoint) apply to Forge, Connect and OAuth 2.0 apps; "API token-based traffic is not affected by the points-based change and remains governed by existing burst limits". A 429 carries `Retry-After`. | Rate limiting of Jira Data Center: not read, UNVERIFIED. | [D] JC-RL |
| Webhooks | `/rest/api/3/webhook` registers webhooks; this backend uses none (non-goal N9). | exist (inf) | [D] JC-OAS |

## C. Linking Jira and GitLab

| Question | Answer | Source |
|---|---|---|
| How does a Jira key become a Link in GitLab? | GitLab matches the uppercase key in an Issue, a Change Request, a Note or a commit message, links to the Jira issue, and links back with a comment in the Jira issue ("USER mentioned this issue in RESOURCE_NAME of [PROJECT_NAME\|COMMENTLINK]") and a reference in the "Web links" section. One cross-reference per GitLab Issue, Change Request or commit. A project sets its own match by a regex (RE2) or a prefix such as `JIRA#`. | [D] GL-JI |
| Where does the key count? | The title or description of a Change Request satisfies the optional merge check "Require an associated issue from Jira" (Ultimate). A branch name that matches the Jira key appends `Closes <JIRA-ID>` to the merge request template. `Closes PROJECT-1` in a commit or merge request that targets the default branch transitions the Jira issue. | [D] GL-JI |
| What does GitLab write into Jira beyond comments? | With the GitLab for Jira Cloud app: links to branches, commits, merge requests (with reviewer and approval status), pipelines, deployments and feature flags in the development panel; up to 500 Jira keys per entity. Jira Data Center uses the Jira DVCS connector, which syncs merge requests, branches and commits at intervals of up to 60 minutes and no builds or deployments. | [D] GL-JD, GL-JC |
| What does Jira expose by API for development information? | The documented `/rest/devinfo/0.10/...` routes store and read development information, but each request "must be signed with either a Connect JWT token or OAuth token" of an app with the `jiraDevelopmentTool` module, so a plain API token of Binocular cannot use them. The route `/rest/dev-status/latest/...` appears in neither official OpenAPI file; [T] c6: 403 anonymously. Reading development information with an API token: UNVERIFIED. | [D] JC-SW; [T] c6 |
| What does Jira expose for the "Web links" reference? | Remote issue links (section B.1) carry `object.url`; that the "Web links" section of the GitLab doc equals the REST remote issue links is an inference (inf). | [D] JC-OAS, GL-JI |
| Which marker identifies the pair when a synchronisation tool copies a ticket? | Candidate 1: a remote issue link on the Jira ticket with `object.url` equal to the GitLab Issue web URL, or a `globalId` the tool sets. Candidate 2: the Jira key in the GitLab Issue title or description, which Binocular reads as a Mention. Candidate 3: a Jira custom field that holds the GitLab Issue URL; custom fields are readable with `GET /rest/api/3/field`. Candidate 4: a GitLab custom field or label that holds the Jira key; not verified. What any named synchronisation tool writes: UNVERIFIED, because this research read no tool docs. | [D] JC-OAS, GL-JI |

Proposal: the marker of the pair is candidate 1, with candidate 2 as the fallback, because both are readable with documented routes on both Jira Cloud and Jira Data Center, and the remote link is a Link that the Provider reports. Undecided: the marker; the trigger is the decision of the team on the synchronisation tool (goal G18 in [`vision.md`](../project/vision.md)).

## D. Extension of the data needs

Verdict words as defined in [`data-needs.md`](../architecture/data-needs.md). Proposal: every row below enters `data-needs.md` after the Product Owner accepts it; this file edits neither `use-cases.md` nor `data-needs.md`.

| Element | Needed by | Provider and API | Status in `CONTEXT.md` | Verdict |
|---|---|---|---|---|
| Time log: one GitLab `Timelog` or one Jira worklog, with author Account, date spent, seconds and optional summary | TU3 | GitLab: GraphQL `timelogs`, no REST (section A.2). Jira: `/issue/{key}/worklog`, `/worklog/updated`, `/worklog/deleted` (section B.2). | Missing. | Term gap. Provider gap closed. Time gap for the edits of a Jira worklog and the deletions on both Providers, which the Providers report only as `updated` and as absence. |
| Time estimate of an Issue (GitLab `time_estimate`; Jira `originalEstimate` and `remainingEstimate`) | PM1, TU3 | GitLab REST `time_stats`, GraphQL `timeEstimate`; Jira `timetracking` field. | Missing. | Term gap. Time gap: the remaining estimate changes, and Jira records changes in the changelog. |
| Time spent per Issue and per Account per week | TU3, PM1 | Computed from the time logs. | Missing. | Derived value. |
| Sprint (Jira) and iteration (GitLab) with state, start, end and member Issues | PM1 | Jira Agile `/board/{id}/sprint`, `/sprint/{id}/issue`; GitLab iterations (catalog section 1.4). | Missing. | Term gap. Provider gap for Jira until an authenticated read is tested. Time gap: the move of an Issue between sprints (section B.3, UNVERIFIED). |
| Milestone | PM1 | GitLab `/milestones`; Jira has none (versions are the nearest). | Missing. | Term gap. |
| Epic | PM1 | Jira Agile `/epic/{key}/issue`; GitLab epics (group scope, catalog section 1.4). | Missing. | Term gap. |
| Version (release) of Jira, `fixVersions` of an Issue | PM1 | Jira `/project/{key}/versions`. | Missing; the catalog proposes a "Release" entity. | Term gap. |
| Board | none | Jira `/board`. | Missing. | Term gap. Proposal: leave out, because no use case reads a board. |
| Component | none | Jira `/project/{key}/components`. | Missing. | Term gap. Proposal: leave out, because no use case reads a component. |
| Issue status category (To Do, In Progress, Done) | PM1, TU2 | Jira `/statuscategory`, `/status`. | The glossary names no "closed Issue" rule. | Term gap. Undecided: how `core` maps a Jira status to closed. |
| Typed Link: Issue to Issue with a link type (Blocks, Relate, Duplicate, and the custom types of one instance) | TL3, PM2 | Jira `issuelinks`, `/issueLinkType`. | Link has no type. | Term gap. |
| Remote link: Jira issue to a URL outside the Source (for example a GitLab Issue) | PM2 | Jira `/issue/{key}/remotelink`. | Link is defined; the glossary does not say that a Link may point outside the Sources of the Project. | Term gap. Provider gap closed for the read; Covered once the Link may name an external URL. |
| Development information of a Jira issue (branches, commits, Change Requests, builds) | PM2, TL1 | `/rest/devinfo/0.10` needs an app signature; `/rest/dev-status` is undocumented (section C). | Missing. | Provider gap. Proposal: do not read it; `core` derives the same Links from the Mentions in the VCS and ITS Sources. |
| Issue changelog: one entry with author, timestamp and the changed fields | TL4, PM1, TU4 | Jira `/changelog`, `expand=changelog`, `/changelog/bulkfetch`. | Missing for Jira. | Reported fact: each entry carries the provider timestamp `created` and the `author`, so history becomes a Reported fact for Jira, not an Observed fact. Whether Jira removes changelog entries: UNVERIFIED. |
| Assignee of an Issue, now and over time | TL4 | GitLab `assignees` ([T] g1); Jira `assignee` plus changelog items of the field `assignee`. | Missing as a term. | Term gap. Time gap for GitLab, where the catalog lists no assignment history. |
| Review approval of a Change Request | TL1 | GitLab `/merge_requests/:iid/approvals` ([T] g7: 200 anonymously); Jira shows reviewer and approval status only as development information. | Missing. | Term gap. Provider gap for Jira. |
| Jira Account identity | TL4, SE1, SE3 to SE5, TU1 to TU4 | Cloud `accountId`; Data Center `name` and `key`; email null when hidden. | Account is defined per Provider instance; Jira is a third namespace next to git and GitLab. | Covered. Undecided: matching a Jira Account to a GitLab Account stays outside the model (Person is not modelled). |
| Visibility restriction per Source and per item (issue security level, project role, worklog or comment visibility; GitLab `confidential` on an Issue) | PM2, roadmap deferred decision "Visibility per Source" | Jira `/project/{key}/securitylevel`, `/permissionscheme`, `/project/{key}/role`; the `visibility` of a worklog or comment; GitLab `confidential` ([T] g1 field). | Missing. | Term gap and Provider gap: the Provider answers for the token user, never for a Reader of Binocular. |

### D.1 Changes to existing rows

- Proposal, TU3 in `use-cases.md`: the column "Data the answer reads" names "time log" instead of "logged time (not a glossary term)", and the "Undecided" about the Providers closes: GitLab holds time logs by GraphQL, Jira by REST. New "Undecided:" text: whether a time log written by a bot Account counts as logged time ([T] j8); the Tutor or the Operator settles the rule.
- Proposal, PM1: the sprint question reads "How many Issues does each sprint, iteration or milestone hold, and how many are closed?" Jira needs an authenticated Jira Software API read.
- Proposal, PM2: the Provider gap for Jira closes for Issues, worklogs and remote links; the marker stays Undecided as in section C.
- Proposal, TL4: "Which Issues does each Account hold?" reads the `assignee` of GitLab and of Jira; "changed an Issue in the last 3 days" reads the Jira changelog.
- Proposal, TL1: approvals stay out until the Product Owner decides; GitLab supplies them, Jira does not.
- Proposal, `provider-entity-catalog.md` section 3 and the TU3 row of `data-needs.md`: replace "GitHub and GitLab lack effort data" by the findings of sections A.2 and A.3.
- Proposal, new use case PM3 (Project manager): "Check whether the logged time fits the estimate." Questions: which Issues exceed their original estimate, and how many hours did the team log per sprint compared with the estimate? Data: Issue, time log, time estimate, sprint. Decision: move scope or add people.

## UNVERIFIED

1. GitLab: who may read time logs of a private project; whether `reset_spent_time` deletes entries; how a negative `/spend` is stored; which timestamp `startTime` and `endTime` filter; whether GitLab records time estimate changes as history.
2. GitHub: absence of a time tracking resource in the REST docs (only community threads found).
3. Jira: the JQL field `worklogAuthor`; whether Jira keeps earlier values of an edited worklog; whether Jira deletes changelog entries; whether the changelog records sprint moves; the separate changelog route on Data Center; the Data Center rate limits; the Data Center routes for comments, versions, statuses and watchers; the expiry of Cloud API tokens.
4. Linking: reading development information with an API token; what any synchronisation tool writes into a ticket or an Issue; GitLab custom fields as a marker; whether "Web links" are REST remote issue links.
5. Authenticated behaviour in general: this research probed only anonymous routes, so the worklog, sprint and board reads on Jira (all 401 anonymously) are documented but not tested.

## Probe log

Anonymous GET requests, 2026-11-19, user agent `research-probe/1.0`, 21 requests, 2 seconds apart. No request carried any name of this repository or its people.

| Id | Route | Status | What it showed |
|---|---|---|---|
| g1 | `gitlab.com/api/v4/projects/278964/issues?per_page=1&order_by=updated_at&sort=desc` | 200 | Issue object with `time_stats`, `assignees`, `milestone`, `iteration`, `epic`, `confidential`; header `RateLimit-Limit: 500`. |
| g2 | `gitlab.com/api/graphql` `timelogs(projectId:"gid://gitlab/Project/278964", first:3)` | 200 | `count` 364; nodes with `spentAt`, `timeSpent`, `user.username`, `issue.iid` or `mergeRequest.iid`; `summary` null. |
| g3 | `gitlab.com/api/graphql` `__type(name:"Timelog")` | 200 | Returned the whole schema (8.7 MB); not used. |
| g4 | `gitlab.com/api/v4/projects/278964/issues/1362/time_stats` | 200 | `total_time_spent` 900, `time_estimate` 0. |
| g5 | `gitlab.com/api/v4/projects/278964/issues/1362/timelogs` | 404 | No REST per-entry route. |
| g6 | `gitlab.com/api/v4/projects/278964/merge_requests/897/time_stats` | 200 | `total_time_spent` 300. |
| g7 | `gitlab.com/api/v4/projects/278964/merge_requests/897/approvals` | 200 | Approval state readable anonymously. |
| j1 | `issues.apache.org/jira/rest/api/2/serverInfo` | 200 | Version 10.3.26, `deploymentType` Server. |
| j2 | `ecosystem.atlassian.net/rest/api/3/serverInfo` | 200 | `deploymentType` Cloud. |
| j3 | `issues.apache.org/jira/rest/api/2/issue/KAFKA-1?fields=...&expand=changelog` | 200 | 15 changelog histories; `worklog.total` 0; no assignee. |
| j4 | `issues.apache.org/jira/rest/api/2/search?jql=timespent > 0 ...&maxResults=1` | 200 | `total` 108046; `timetracking.timeSpentSeconds` 7800; assignee with `name` and `key`, no email; the `worklog` field absent from the response. |
| j5 | `issues.apache.org/jira/rest/api/2/issueLinkType` | 401 | Authentication needed. |
| j6 | `issues.apache.org/jira/rest/api/2/worklog/updated?since=1767225600000` | 401 | Authentication needed. |
| j7 | `issues.apache.org/jira/rest/agile/1.0/board?maxResults=1` | 401 | Authentication needed. |
| j8 | `issues.apache.org/jira/rest/api/2/issue/CASSSIDECAR-494/worklog` | 200 | 13 worklogs with `author`, `updateAuthor`, `started`, `created`, `updated`, `timeSpentSeconds`, `comment`; author `githubbot`. |
| c1 | `ecosystem.atlassian.net/rest/api/3/project/search?maxResults=3` | 200 | `total` 100, `isLast` false (offset pagination). |
| c2 | `ecosystem.atlassian.net/rest/api/3/search/jql?jql=project = AA ...&maxResults=1` | 200 | `nextPageToken`; reporter with `accountId`, no `emailAddress`; `worklog.total` 0. |
| c3 | `ecosystem.atlassian.net/rest/api/3/issueLinkType` | 200 | 18 link types. |
| c4 | `ecosystem.atlassian.net/rest/agile/1.0/board?maxResults=1` | 401 | Authentication needed. |
| c5 | `ecosystem.atlassian.net/rest/api/3/worklog/updated?since=1767225600000` | 401 | Authentication needed. |
| c6 | `ecosystem.atlassian.net/rest/dev-status/latest/issue/summary?issueId=278908` | 403 | Undocumented route exists; permission denied anonymously. |

Documents read: GL-TT, GL-I, GL-MR (time tracking sections), GL-GQL, GL-O, GL-Q, GL-M, GL-E, GL-RL, GL-JI, GL-JD, GL-JC, JC-OAS and JC-SW (parsed as OpenAPI files), JC-RL, JC-BA, JC-JQL, JC-SEC, JC-PRIV, JDC, JDC-AG, JDC-PAT. The Jira Cloud intro page and the changelog entry CHANGE-2046 did not load; the "being removed" statement comes from the OpenAPI file.
