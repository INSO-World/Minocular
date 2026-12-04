# Public Jira instances with anonymous read access

Feasibility check for a tool that mirrors Jira data. Probed on 2026-11-19 with anonymous, read-only GET requests and user agent `research-probe/1.0`. Total requests: 50 (limit 60). Per instance: at most 6.

## 1. Instance results

"search" is the `/rest/api/2/search` status for `timespent > 0` (A) and for all issues (B). "not seen" means the value was not returned.

| URL | Deployment and version | Total issues | Issues with timespent > 0 | serverInfo | search | changelog | worklog | agile board | issueLinkType |
|---|---|---|---|---|---|---|---|---|---|
| https://jira.mongodb.org | Server 11.3.12 | 216314 | 6 | 200 | 200 / 200 | 200 | 200 (0 worklogs on sample) | 401 | 401 |
| https://jira.mariadb.org | Server 8.20.16 | 55946 | 25933 | 200 | 200 / 200 | 200 | 200 (1 worklog on sample) | 401 | 200 |
| https://jira.xwiki.org | Server 9.3.0 | 50901 | 293 | 200 | 200 / 200 | 200 | 200 (1 worklog on sample) | 401 | 401 |
| https://jira.atlassian.com | Server 10.3.26 | 362182 | 5227 | 200 | 200 / 200 | 200 | 200 (0 worklogs on sample) | 401 | 401 |
| https://issues.jenkins.io | Server 11.3.12 | 29390 | not seen | 200 | 400 / 200 | not seen | skipped (no sample) | 401 | 401 |

Jenkins rejects the timespent query anonymously: `Field 'timespent' does not exist or this field cannot be viewed by anonymous users.`

Known from earlier work, not re-probed: issues.apache.org (Data Center 10.3.26) and ecosystem.atlassian.net (Cloud).

## 2. Sample values

Only two instances returned worklogs. The third example is not seen.

- jira.mariadb.org, R2DBC-89: author "Diego Dupin", started 2023-09-15T10:17:00.000+0000, timeSpentSeconds 86400.
- jira.xwiki.org, XWIKI-19955: author "Marius Dumitru Florea", started 2017-01-19T15:07:00.000+0100, timeSpentSeconds 7200.
- Third worklog example: not seen.

Changelog entry (jira.xwiki.org, XWIKI-19955): field "timespent", from null, to "7200", created 2017-01-19T15:07:16.000+0100.

## 3. Findings

- Worklogs: jira.xwiki.org and jira.mariadb.org return worklogs anonymously. jira.mariadb.org has the most time-tracked issues (25933 with timespent > 0). Zero worklogs on the sampled issues at jira.mongodb.org and jira.atlassian.com do not prove that none exist.
- Sprints and boards: no instance exposed the Agile API anonymously. All five returned 401 on /rest/agile/1.0/board, so sprints, boards and epics are not readable anonymously here.
- Remote links to GitLab or GitHub: not probed (the request budget did not cover /remotelink). Not verified.
- Issue link types: readable anonymously only on jira.mariadb.org (Blocks, Duplicate, Issue split, PartOf, Problem/Incident, Relates). 401 elsewhere.
- Jenkins rejects time tracking queries anonymously (400), so timespent reads fail there. Its total counts still work.
- Impossible anonymously, as far as tested: boards, sprints, the Agile API, and the Agile-based views of epics. The jira.mongodb.org issue that matched the timespent > 0 search returned a null timespent field, so search counts are not confirmed against field values.

## 3a. Authenticated probes on issues.jenkins.io

Probed on 2026-11-19 with a personal access token of the Product Owner (`Authorization: Bearer`), 12 read-only GET requests, 1.5 seconds apart. The token is in no file of this repository.

| Route | Status | What it showed |
|---|---|---|
| `/rest/api/2/myself` | 200 | The token authenticates. |
| `/rest/agile/1.0/board?maxResults=50` | 200 | 22 boards, of the types scrum and kanban. |
| `/rest/agile/1.0/board/181/sprint` | 200 | 4 sprints, all closed. Fields: `id`, `name`, `state`, `startDate`, `endDate`, `completeDate`, `activatedDate`, `originBoardId`, `autoStartStop`, `synced`. |
| `/rest/agile/1.0/sprint/{id}/issue` | 200 | 60 issues in the last sprint of board 181. |
| `/rest/api/2/issue/JENKINS-57692?expand=changelog` | 200 | The changelog records the fields `Sprint`, `Epic Link`, `Rank`, `status` and `resolution`, so the changelog records each move of an issue between sprints. |
| `/rest/api/2/search` with `timespent > 0` | 400 | Rejected also with the token; time tracking is off on this instance (inf). |
| `/rest/api/2/worklog/updated?since=1735689600000` | 200 | 0 worklogs since 2025-01-01T00:00Z. |
| `/rest/api/2/issueLinkType` | 200 | 6 link types: Blocks, Cause, Dependency, Duplicate, Related, Relates. |
| `/rest/api/2/issue/{key}/remotelink`, 3 most recently updated issues of the project JENKINS | 200 | 0 remote links on each of the 3 issues. |

Findings of the authenticated probes:

- With a token, the Jira Software Agile API returns boards, sprints and the issues of a sprint on Jira Data Center.
- The changelog records the field `Sprint`, so the move of an issue between sprints is a Reported fact. This answers the item "whether the changelog records sprint moves" of [`jira-and-gitlab-time-tracking.md`](./jira-and-gitlab-time-tracking.md), section "UNVERIFIED".
- issues.jenkins.io holds no worklogs, so worklogs need another instance, for example jira.mariadb.org (section 1).
- Remote links: 0 on 3 issues; 3 issues are too few to judge the instance.

## 3b. Authenticated probes on jira.xwiki.org

Probed on 2026-11-19 with a personal access token of the Product Owner (`Authorization: Bearer`), 18 read-only GET requests, 1.5 seconds apart. The token is in no file of this repository. The output of the probe holds counts and field names only, no person data.

| Route | Status | What it showed |
|---|---|---|
| `/rest/api/2/myself` | 200 | The token authenticates. |
| `/rest/agile/1.0/board` | 200 | 2 boards, of the types scrum and kanban. |
| `/rest/agile/1.0/board/{id}/sprint` of the scrum board | 200 | 2 sprints, of the states active and future. |
| `/rest/api/2/search` with `timespent > 0`, and with `originalEstimate > 0` | 200 | 293 issues with time spent; 125 issues with an original estimate. |
| `/rest/api/2/issue/XWIKI-9292/worklog` | 200 | 1 worklog with the fields `author`, `updateAuthor`, `started`, `created`, `updated`, `timeSpent`, `timeSpentSeconds`, `comment`; its `updated` differs from its `created`, so the worklog was edited after it was logged. |
| `/rest/api/2/issue/XWIKI-9292?expand=changelog` | 200 | The changelog records the fields `timespent`, `timeestimate` and `WorklogId`, plus `RemoteIssueLink`, `Link`, `Fix Version`, `assignee`, `labels`, `status`, `resolution`, `summary`, and the custom fields `Pull Request Status`, `Tests`, `Documentation`, `Documentation in Release Notes` and `Duration (Work Hours)`. 5 items of the field `WorklogId` have an empty `to`, on an issue that holds 1 worklog now. |
| `/rest/api/2/worklog/updated?since=1735689600000` | 200 | 1 worklog updated since 2025-01-01T00:00Z. |
| `/rest/api/2/worklog/deleted?since=1735689600000` | 200 | 0 worklogs deleted since 2025-01-01T00:00Z. |
| `/rest/api/2/issueLinkType` | 200 | 4 link types: Causality, Dependency, Duplicate, Related. |
| `/rest/api/2/issue/{key}/remotelink`, 4 most recently fixed issues of the project XWIKI | 200 | 0 remote links on each of the 4 issues. |
| `/rest/api/2/project/XWIKI/securitylevel` | 200 | 1 issue security level. |
| `/rest/api/2/field` | 200 | 72 fields, of which 32 are custom fields, among them `Sprint`, `Story Points`, `Original story points`, `Epic Link`, `Parent Link`, `Pull Request Status`, `Development`, `Flickering Test`, `CVSS Score` and `Similar issues`. |

Findings of the authenticated probes:

- With a token, the incremental routes `/worklog/updated` and `/worklog/deleted` answer on Jira Data Center.
- The changelog records worklog changes as items of the field `WorklogId`, next to the changes of `timespent` and `timeestimate`. Whether an item with an empty `to` marks the deletion or the addition of a worklog is UNVERIFIED; the 5 such items on an issue with 1 worklog suggest deletions (inf).
- An edited worklog shows only its newest values and the time of the edit (`updated`); the changelog keeps the earlier `timespent` total of the issue.
- Each Jira instance defines its own custom fields. jira.xwiki.org marks flaky tests in the custom field `Flickering Test` and the state of a GitHub pull request in the custom field `Pull Request Status`, so data that the use cases need (TL5, PM1) can sit in a custom field whose name only the instance knows.
- Remote links: 0 on 4 fixed issues, although the changelog of XWIKI-9292 records a `RemoteIssueLink` change; 4 issues are too few to judge the instance.

## 3c. Random sample of 24 issues per instance

Probed on 2026-11-19 with the two personal access tokens of sections 3a and 3b. The probe drew 24 distinct offsets of the search `ORDER BY created ASC` with the Python generator `random.Random(2026)`, read each issue with `fields=*all&expand=changelog`, and read its remote links: 50 read-only GET requests per instance, 1.2 seconds apart. The output holds counts, field names and the host names of remote links, no person data. A sample of 24 shows what is common; an element that no sampled issue holds can still exist on the instance.

| Measure | jira.xwiki.org (50,901 issues) | issues.jenkins.io (33,184 issues) |
|---|---|---|
| Projects in the sample | 8 | 3 |
| Created, earliest and latest year | 2005 and 2026 | 2007 and 2025 |
| Issue types | Bug 14, Task 5, Improvement 4, Sub-task 1 | Bug 12, New Feature 4, Improvement 4, Task 4 |
| Status category | Done 14, To Do 7, In Progress 3 | Done 17, To Do 7 |
| Issues with an assignee | 17 of 24 | 13 of 24 |
| Issues with a component | 19 of 24 | 24 of 24 |
| Issues with a fix version | 14 of 24 | 0 of 24 |
| Issues with labels | 9 of 24 | 6 of 24 |
| Issues with issue links | 5 of 24 (Related 7, Causality 1, Dependency 1) | 4 of 24 (Duplicate 3, Related 3) |
| Issues with a remote link | 1 of 24 (host github.com) | 0 of 24 |
| Issues whose description or comments name a GitHub pull request, a commit hash of 40 hex digits or GitLab | 4 of 24 | 3 of 24 |
| Issues with time spent or a worklog | 0 of 24 | 0 of 24 |
| Issues with a sprint | not seen | 1 of 24 |
| Changelog histories per issue, minimum, median and maximum | 0, 4, 13 | 0, 5, 12 |
| Comments per issue, minimum, median and maximum | 0, 1, 10 | 0, 1, 18 |
| Most changed fields in the changelog (items) | status 33, resolution 27, assignee 26, Fix Version 25, summary 10, Link 9 | status 39, resolution 25, assignee 13, Workflow 11, Link 8, description 8 |
| Custom fields filled on most issues | Development 24, Rank 24, Time in Status 17, Difficulty 17, Date of First Response 12 | Development 24, Rank 24, Epic Link 4 |

The custom field `Development` holds a summary of the development information that a GitHub integration writes into Jira: the number of pull requests per state (open, merged, declined), the Provider (GitHub) and the number of failed and successful builds. The probe read the field on 3 fixed issues of jira.xwiki.org. The field holds counts and states only, no id of a pull request and no commit hash.

Findings of the sample:

- Time tracking is rare in these open-source instances: 0 of 48 sampled issues hold time spent, which fits the 293 of 50,901 issues (0.6 %) of jira.xwiki.org in section 3b. Worklogs of an industrial Jira, such as the customer Jira of the team of JG, may differ; the Product Owner checks one before the data model of time logs is drawn.
- The assignee, the status and the resolution change often in the changelog, so the history of the assignee (TL4) and of the status (PM1, TU2) is available as Reported facts.
- Every sampled issue has a status category (Done, To Do or In Progress), which can decide whether an Issue is closed.
- A description or a comment names a pull request or a commit in 7 of 48 issues, a remote link exists in 1 of 48 issues, so Links from Mentions are more common than reported remote links in these instances.
- The custom field `Development` can check the number of pull requests and builds that Binocular links to an issue, but cannot produce the Links, because the field holds no ids.
- The fix version (jira.xwiki.org) and the sprint (issues.jenkins.io) depend on how each instance is used: one instance fills the field on 14 of 24 issues, the other on 0 or 1 of 24.

## 4. Not verified

- Remote links (/issue/KEY/remotelink) on any instance.
- Project roles, comment contents, epics and versions as API routes (fixVersions appeared only on sampled issues).
- Project counts (no /project call was made).
- A third worklog example.
- Changelog on jira.jenkins.io (timespent query failed, so no sample issue).
- Agile API on any instance beyond the 401 on the board route.

Hosts that did not give a usable serverInfo answer:
- Redirect (301): jira.percona.com, issues.redhat.com, jira.sonarsource.com, issues.liferay.com, jira.spring.io, issues.alfresco.com, jira.opendaylight.org, jira.sakaiproject.org, issues.jboss.org, jira.hibernate.org.
- No connection (000): jira.hyperledger.org, jira.lsstcorp.org, issues.sonatype.org, jira.openmrs.org, jira.talendforge.org, jira.ow2.org, jira.nuxeo.com, jira.mulesoft.org, jira.opensearch.org.
- Other: jira.secondlife.com (403), jira.jboss.org (400).

## 5. Probe log

Status codes per route. A = search timespent > 0 with expand=changelog; B = search all; C = /issue/KEY/worklog for the issue from A; D = /rest/agile/1.0/board; E = /rest/api/2/issueLinkType.

| Route | jira.mongodb.org | jira.mariadb.org | jira.xwiki.org | jira.atlassian.com | issues.jenkins.io |
|---|---|---|---|---|---|
| /rest/api/2/serverInfo | 200 | 200 | 200 | 200 | 200 |
| A search timespent > 0 | 200 | 200 | 200 | 200 | 400 |
| B search all | 200 | 200 | 200 | 200 | 200 |
| C worklog | 200 | 200 | 200 | 200 | skipped |
| D agile board | 401 | 401 | 401 | 401 | 401 |
| E issueLinkType | 401 | 200 | 401 | 401 | 401 |

No route was retried after 401, 403, 400 or 404.
