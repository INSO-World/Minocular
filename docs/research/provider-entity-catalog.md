# What else lives in a GitHub repo / GitLab project: entity catalog

Researched 2026-11-08 for the question "what beyond commits, issues, PRs/MRs + comments, pipeline runs?".
Companion to [provider-update-detection.md](./provider-update-detection.md) (issues/PRs/CI change-detection detail lives there, not repeated here).
Legend: **[D]** stated in docs (URL given), **[T]** tested live, unauthenticated, 2026-11-08 (probe list in §6), **(inf)** inference, **UNVERIFIED** docs silent / not checked.
Docs versions seen: GitHub REST `X-GitHub-Api-Version: 2026-03-10`; GitLab docs ~19.x (self-managed may differ).
Rate caveat [T]: unauthenticated GitHub probes exhausted the 60/h IP budget mid-session; several endpoints could not be re-probed (marked).

## 1. Entity catalog

URL shorthands: GH-R = `https://docs.github.com/en/rest/...`, GL = `https://docs.gitlab.com/ee/api/...`. "Anon" = result of my unauthenticated probe.

### 1.1 People, identity, membership (the architect's "users")

| Entity | Provider & API | What it is / holds | SE research value | Access & caveats |
|---|---|---|---|---|
| Repo collaborators | GH `GET /repos/{o}/{r}/collaborators` (+ `/{u}/permission`) [D GH-R/collaborators/collaborators] | Direct+team-derived members with `permissions` booleans and `role_name` ("highest role ... repo, teams, organization, enterprise") | Role/permission structure of a project team; core-vs-peripheral contributor split beyond commit counts | Requires caller write/maintain/admin on repo + `read:org`/`repo` scopes [D]. Docs: "not a way to differentiate between an organization level grant and a repository level grant" [D] — role is effective, not provenance |
| Org membership | GH `GET /orgs/{org}/members`, `/public_members` [D GH-R/orgs/members] | Org member logins; concealed members only for org members; publicized membership for anyone | Org/team affiliation networks; identity enrichment | [T] `cli` org members returned 200 anon. Membership check returns **302** for non-members (hidden status, not a 404) [D] |
| Teams | GH `GET /orgs/{org}/teams`, `.../teams/{slug}/repos`, `/user/teams` [D GH-R/teams/teams] | Team hierarchy (child teams), repo grants, `members_count`; `secret` teams visible only to members/owners | Formal sub-team structure; ownership mapping | Org-level access needed (`read:org`); a repo-scoped fine-grained token is limited to its org's teams [D]. Not repo-scoped — needs org token |
| Project members | GL `GET /projects/:id/members` and `/members/all` (inherited+invited+ancestor-group, highest `access_level` wins) [D GL project_members/] | GitLab access_level 10 Guest … 50 Owner, `state`, expiry, `created_by` | Same as collaborators; GL models membership with numeric levels incl. Guest/Reporter (finer than GH pull/triage) | Token needed: [T] anon → 401. Docs: "viewable by the authenticated user"; no anon path documented [D]. `state` filter Premium/Ultimate [D] |
| User profile | GL `GET /users`, `GET /users/:id` [D GL users/] | Any authenticated user can enumerate all users; non-admins see trimmed objects (`id, username, name, state, avatar_url, web_url`; single GET adds `bio, location, public_email, job_title, pronouns, followers/following`) — never primary email/2FA/IP | Backfilling Account rows; `public_email` is a sanctioned cross-signal (see §2) | [T] anon `/users` → 403. Keyset paging mandatory >50k results (GL 17.0) [D]. `GET /users/:id/memberships` is **admin-only** [D] |
| GitHub user profile | GH `GET /users/{u}`, GraphQL `user` | Public profile fields | Same backfill purpose | Not probed this round (rate limit); standard public read (inf) |

### 1.2 Releases, tags, labels, milestones

| Entity | Provider & API | What it holds | SE research value | Access |
|---|---|---|---|---|
| Releases | GH `GET /repos/{o}/{r}/releases[ /latest /tags/{tag}]` [D GH-R/releases/releases] | `tag_name`, `prerelease`, `draft`, `published_at`, `immutable`, assets with `download_count`; `POST .../generate-notes` lists contributors since last release [D] | Release cadence/lead time, versioning practice, adoption via asset downloads (proxy for user base) | Published releases public [T 200 on cli/cli]; drafts only with push access [D]. GL releases 403 anon (below) — asymmetry |
| Releases | GL `GET /projects/:id/releases`, `/permalink/latest`, `/evidence` [D GL releases/] | Same plus embedded `commit`, `milestones[]`, `assets.links` (link_type other/runbook/image/package), `released_at` with `upcoming_release`/`historical_release` flags [D] | As GH; milestones-in-release links release↔ITS for free | [T] anon → **403** (token needed on gitlab.com despite public project); docs describe only token auth [D] |
| Tags | GH `GET /repos/{o}/{r}/tags` [T 200]; GL `GET /projects/:id/repository/tags` [T 200] | Plain git tag refs (GH releases list excludes non-release tags [D]) | Release-vs-tag hygiene, long-lived branch/tag archaeology | Both anon-readable |
| Milestones | GH `GET /repos/{o}/{r}/milestones` [T 200]; GL `/milestones` [T 401 anon] | Title, due date, open/closed counts | Deadline adherence, planning granularity, time-to-milestone | GL also has group milestones [D GL milestones/ page not read this round] |
| Labels | GH documented endpoint, not probed (rate limit); GL `/labels` [T 401 anon] | Name, color, description (GL `weighted`?) | Taxonomies, triage workflow, topic tagging over time | GH labels are repo-scoped; GL resource label-events exist per issue (see companion doc) |

### 1.3 Conversational & documentation content

| Entity | Provider & API | What it holds | SE research value | Access |
|---|---|---|---|---|
| Discussions (Q&A forum) | GH `GET /repos/{o}/{r}/discussions` — REST exists: [T 200 anon, cli/cli]; response carries `category` (name, emoji, `is_answerable`), `answer_chosen_at/by`, `comments_count`, `locked`, `state`. Docs page 404s at old slug; GraphQL `Discussion` also exists (docs name GraphQL for Projects-family features) | Support/Q&A and RFC threads *outside* the issue tracker, with accepted-answer semantics | Help-seeking, onboarding, community support networks; answer-latency analyses; distinguishes "contribution" from "usage" | Anon 200 [T]. Comments via `/discussions/{n}/comments` (docs unread, UNVERIFIED path). **GitLab has no repo-level Discussions feature equivalent**; its "discussions" = note threads on issues/MRs (already core); top-level project "Discussions" boards exist in UI — API: UNVERIFIED |
| Wiki | GH: **no REST wiki section**; `/repos/{o}/{r}.wiki/contents` 404 for repos with wikis, anon [T]; auth behaviour UNVERIFIED. Wiki-about page mentions local editing but not clone URL [D] | Markdown page set with own history | Doc evolution, knowledge decay, onboarding material | Effectively VCS-only access on GH (clone `.wiki.git` — commonly reported, **UNVERIFIED** here) |
| Wiki | GL `GET /projects/:id/wikis`, `/wikis/:slug` (+`version` SHA param) [D GL wikis/] | slug/format/content; retrievable by version SHA but **no endpoint enumerates history** [D]; notes exist on wiki pages per docs nav | Same | [T] anon list → 403; rate-limit note for unauthenticated reads exists [D] (conflict, UNVERIFIED) |
| Reactions / award emoji | GH per-target list endpoints for issues, issue comments, PR review comments, commit comments, releases [D GH-R/reactions/reactions], content enum `+1,-1,laugh,confused,heart,hooray,rocket,eyes` [D]; GL award_emoji on issues/MRs/notes (page read: issue sample) [D GL award_emoji/] | Who reacted with what, when (GL) / counts+who (GH) | Lightweight sentiment & prioritisation signals invisible in text; 👍/👎 studies | GH [T 200 anon]. GL [T 200 anon on issue award list]. GH releases reject `-1/confused` [D] — enum differs per target |
| Snippets / gists | GH `GET /gists/public`, `/users/{u}/gists`, revisions `/gists/{id}/commits` (`committed_at`, `change_status.additions/...`) [D GH-R/gists/gists]; GL `GET /snippets/public`, project snippets `/projects/:id/snippets` [D GL snippets/] | Scratch code outside repos, with revision history | Informal knowledge sharing, off-tracker work | GH anon 200 [T]; GL anon → 401 both [T]. **Gists are user-scoped, not repo-scoped** — a repo-centric indexer can only discover them via users (inf). GL creation rate-limited 300/h/user [D] |
| Community health files | GH `GET /repos/{o}/{r}/community/profile`: `health_percentage`, files (readme, contributing, templates, license SPDX, code_of_conduct) [D GH-R/metrics/community] | Presence/absence of governance artifacts | Repo maturity, governance/co-COE adoption studies | [T 200 anon]; fork repos excluded [D]. Funding notifications endpoint not on the page I read (UNVERIFIED) |

### 1.4 Planning containers

| Entity | Provider & API | What it holds | SE research value | Access |
|---|---|---|---|---|
| Projects (boards/tables) | GH Projects V2: **GraphQL only** — docs: "You can also use the GraphQL API ... take even greater control of your project" [D `docs.github.com/en/issues/planning-and-tracking-with-projects/learning-about-projects/about-projects`]; classic Projects REST routes return 404 (decommissioned) [T] | Items, custom fields, dates, iterations | Plan-vs-actual drift, workload management practice | Token + org-level scope; per-item GraphQL cost (companion doc §1.6). [T] route probe consumed the anon budget |
| Issue boards | GL `GET /projects/:id/boards`, `/boards/:id/lists` [D GL boards/] | Board + column→label mapping; filtering params (`milestone_id`, `weight`...) Premium/Ultimate | Kanban structure, workflow modelling | "Every call to this API requires authentication" [D]; [T 401 anon]. Group boards: docs-unread, UNVERIFIED |
| Iterations | GL `/projects/:id/iterations` [T 200 anon] | Time-boxed sprints (Cadences) | Sprint-level aggregation | [T]; GH equivalent = GraphQL iterations (schema, UNVERIFIED here) |
| Epics | GL `/groups/:id/epics` [T 200 anon on public group] | Hierarchical issue grouping above projects | Portfolio structure | Group-scoped, not project-scoped; tier caveats UNVERIFIED |

### 1.5 CI-adjacent extras

| Entity | Provider & API | What it holds | SE research value | Access |
|---|---|---|---|---|
| Environments & deployments | GH `GET /repos/{o}/{r}/environments`, `/deployments` (fields `ref, sha, environment, task, payload`) [D GH-R/deployments/deployments]; GL `/projects/:id/environments` (fields `name, slug, tier, external_url, state`, embedded `last_deployment` with job/pipeline/commit) [D GL environments/]; GL deployments = separate resource [D nav] | What was deployed where/when from which ref | CD maturity, deploy frequency/lead time (DORA), environment topology | GH [T 200 anon]; GL [T 401 anon]. Deploy *statuses* endpoints exist (paths unread, UNVERIFIED) |
| Workflow artifacts | GH `GET /repos/{o}/{r}/actions/artifacts` (+ per-run) [D GH-R/actions/artifacts]: `size_in_bytes`, `expired`, `expires_at`, `digest` | Build outputs metadata (content expires) | Build-size trends, cache/test-output archaeology | Readable "anyone with read access" on public repos [D]; [T 200 anon]; download = 302 temp URL 1 min [D]. GL artifacts via jobs API (companion doc GL-J; artifact-list paths unread, UNVERIFIED). **Retention expires content — metadata-only mirror is the only stable option** (inf) |
| Check runs/suites, jobs | See companion doc §1.5 | — | — | — |
| MR approvals | GL `GET /projects/:id/merge_requests/:iid/approvals` [T 200 anon] | Approval state/rules per MR | Review stringency, gate analysis vs GH "review" — GH has no separate approval object (a review *is* the approval) (inf) | Params/rules endpoints unread (UNVERIFIED) |

### 1.6 Security & packages

| Entity | Provider & API | What it holds | SE research value | Access |
|---|---|---|---|---|
| Code scanning alerts | GH `GET /repos/{o}/{r}/code-scanning/alerts` [D GH-R/code-scanning/code-scanning]: `rule` (id, severity, tags), `tool`, `most_recent_instance` (file/line/commit_sha), states open/closed/dismissed/fixed, `before/after` cursors | SAST findings lifecycle incl. **fix/dismiss timelines** | Vulnerability introduction→fix lead time, tool adoption, false-positive practice | Anon 401 [T]; read needs token w/ `public_repo` (public) or `security_events` [D] — GHAS licence not required to *read* alerts per docs [D] |
| Secret scanning alerts | GH `GET /repos/{o}/{r}/secret-scanning/alerts` [D] + `validity` filter | Detected leaked secrets, active/inactive | Leak frequency/handling | Token + **admin of repo or org** [D]; [T 401 anon]. Dependabot alerts similarly auth-gated [T 401] |
| Repo security advisories | GH `GET /repos/{o}/{r}/security-advisories` + GHSA ids, CVE request, private forks [D GH-R/security-advisories/repository-advisories] | Published (and draft) vuln advisories | Coordinated-disclosure studies | "Anyone can access any published security advisory on a public repository" [D]; [T 200 anon]. Global GHSA DB endpoints (`/advisories`) exist but unread (UNVERIFIED). Dependency-graph SBOM endpoint [T 200 anon]. GL: `/projects/:id/vulnerabilities` exists (auth needed) [T 401]; `findings` path 404 [T]; tier gating UNVERIFIED |
| Packages / registry | GH `GET /orgs|/user|/users/{u}/packages...` for `npm, maven, rubygems, docker, nuget, container` [D GH-R/packages/packages]; GL `GET /projects/:id/packages`, `/groups/:id/packages`, `/registry/repositories`, packages↔pipelines link [D GL packages/] | Published artifacts, versions, download metadata | Build-vs-publish pipelines, artifact ecosystem role | **GH: every packages endpoint requires a token (`read:packages`) even for public packages** [D]. GL: anon OK for public projects [T 200 both list routes] |

### 1.7 Activity feeds & metrics (pointers, mostly covered elsewhere)

- Repo/user events APIs, issue-events feed, GH Archive: analysed in [provider-update-detection.md §1.2](./provider-update-detection.md) — GH: 30-day window, 300 events, no edits/deletes; GL: 3-year project activity, no MR events; GH Archive: hourly files since 2015. Those limits carry over: the event feed cannot be a source of *records*, only of *hints* [D there].
- GH stats: `community/profile` [T 200], `stats/contributors` [T 200 — 202-while-computing behaviour is documented elsewhere, not re-read: UNVERIFIED]; participation/commit-activity endpoints exist [D index] — repo-level contribution totals without per-commit parsing.
- GH traffic (`/traffic/clones|views|referrers|paths`): 14-day window, needs **write access**, count+uniques [D GH-R/metrics/traffic]; [T 401 anon]. Research-hostile: personal, short-window, admin-gated — flag for GDPR/ToS review before any use (inf).
- GL `/projects/:id/events` [T 200 anon], `/statistics` [T 401 anon].

## 2. Account & membership data without a full-org token

- **Repo-scoped you get:** comment/commit/issue *authors* (user objects ride along on every item) — always available. Beyond that: GH `collaborators` needs repo write+ (i.e., the owner must co-operate) [D]; GL `members/all` needs only *a token* and works per-project, so with a per-project PAT you get the full membership ladder (Guest→Owner) including inherited grants [D+T 401-anon]. This is a real asymmetry: GitLab exposes project membership to any viewer; GitHub exposes effective collaborators only to privileged users.
- **Org-scoped you need org access for:** GH org membership lists expose only publicized members to outsiders [T 200 on a public org] and concealed membership is hidden by design (302) [D]; team trees need org-visible tokens [D]; GL `users/:id/memberships` is admin-only [D].
- **Implication for the per-provider Account** (facts, not a decision): provider user ids never collide but also never align (GitHub login ≠ GitLab username ≠ commit email); GL offers one sanctioned cross-signal, `public_email` on single-user GET [D]. Role/membership facts are *properties of an Account within one Project* — the container Binocular already has per provider. Nothing in either API lets you join identities across providers without user-consent-style matching (inf).

## 3. Jira parallel (awareness only — not verified this pass)

- Boards: Agile board resources (board list, per-board backlog/epics) — Scrum/Kanban structure.
- Versions (FixVersion): release containers tied to issues — closest thing to a release plan.
- Components: subsystem taxonomy on issues, like labels but hierarchical-ish.
- Worklogs: logged time per issue with author. Verified in [jira-and-gitlab-time-tracking.md](./jira-and-gitlab-time-tracking.md); GitLab has time tracking too, so the earlier claim here that GitHub and GitLab lack effort data was wrong for GitLab.
- Users: Atlassian account ids (stable, opaque), display name/email behind consent gates — third identity namespace; never mergeable to GH/GL ids.
- Watchers/voters + issue changelog: attention and full field-history as events (changelog is the Jira Fact analogue).
Superseded: [jira-and-gitlab-time-tracking.md](./jira-and-gitlab-time-tracking.md) verifies this section against the Atlassian docs and public Jira instances.

## 4. Mapping to Binocular's model (mapping only, no decisions)

| Provider entity | Existing entity it could feed | Or needs |
|---|---|---|
| git tags, releases, release assets | — (Commit is commit-scoped) | NEW: Release (Tag may fold into VCS refs) |
| Milestones, labels | Issue attributes / Link edges | Probably NEW first-class (Label/Milestone) if analysed cross-project; events already seen via companion doc |
| Discussions + comments | Issue + Note shape (thread, author, timestamps) | Answer-semantics (`answer_chosen_by/at`, category) fit neither cleanly → NEW or Issue-subtype, open |
| Wiki pages (+ GL version SHAs) | Note-like text blobs; Fact for revisions | NEW: Page + Revision; GH access is git-side only |
| Members/collaborators/teams | Account (identity row exists) | NEW: Membership/Role relation per Project+Account |
| Reactions / award emoji | — (Note is textual) | NEW: Reaction |
| Boards, lists, Projects V2 items, iterations, epics | Link (issue↔board) at best | NEW planning entities + likely org-level scope |
| Environments, deployments | Link (ref→commit→environment) | NEW: Environment/Deployment or fold into Pipeline Run as attributes — open |
| Packages + versions | Link to Pipeline (GL ships the link itself [D]) | NEW: Package |
| Security alerts/advisories | Note/Link to commit instance | NEW: Alert/Advisory (lifecycle states distinct from Issue) |
| Snippets/gists | — (user-scoped discovery problem on GH) | NEW: Snippet; may sit outside the Project container concept |
| Artifacts | Attach to Pipeline Run | Attributes suffice; content expires [D] |
| Community profile / traffic stats | — | Project-level stat facts, if ever; traffic is privacy-toxic (inf) |
| Events feeds / GH Archive | Fact (append-only log) | No new entity — ingestion-source question, see companion doc |

Source-kind view (facts, not decisions): releases/tags/environments/artifacts live in the *repository/CI* containers already bound per Project; Discussions/wiki/boards/packages/security are additional endpoints on the *same* GitHub repo / GitLab project container — no provider introduces a new container above Project, except org-scoped things (teams, org packages, GH Projects V2, GL group epics) which currently have **no home** in a Project-scoped Source model (inf).

## 5. UNVERIFIED / docs silent

1. GH Discussions REST docs page (old slug 404s); discussion-comments endpoint path; GraphQL parity.
2. GH wiki: any authenticated API route; `.wiki.git` clone availability (widely reported, unread here). GL wiki page-history enumeration (docs show version-by-SHA only) and wiki-as-git-repo claim.
3. GL tier gating for: vulnerabilities API, group boards, epics, `state` member filter beyond what pages said.
4. GH funding-notifications endpoint; global GHSA `/advisories` endpoints; deploy-statuses endpoints; GL job-artifact list paths; GL approvals params/rules.
5. Which of the 403s are gitlab.com anti-scraping vs by-design (GL releases/wikis 403-anon contradicts a docs rate-limit note for anon wiki reads).
6. GH `stats/contributors` 202/compute behaviour; traffic ToS/GDPR constraints (not docs-covered).
7. Jira: everything in §3.
8. GH Projects V2 GraphQL node limits specific to projects; classic Projects decommission announcement (only probed 404).
9. Whether GL project `members/all` is visible to a token holder who is *not* a project member on a public project (docs: "viewable by the authenticated user", ambiguous).

## 6. Probe log

Unauthenticated, 2026-11-08, `/tmp` scripts: 20 GitHub routes (cli/cli + octocat + orgs/cli + gists; incl. 404-checks for `.wiki` contents and classic projects) and 24 GitLab routes (gitlab-org/gitlab id 278964, group 9970, global lists). GitHub anon budget exhausted near the end; two follow-up GH probes were not run. Doc pages read this pass: collaborators, orgs/members, teams, releases, reactions, metrics/community+traffic(index), deployments, packages, gists, code-scanning, secret-scanning, security-advisories, actions/artifacts, discussions(404), projects-about, wikis-about(→no API mention); GL project_members, releases, wikis, boards, packages, snippets, award_emoji, environments, users, about-projects.
