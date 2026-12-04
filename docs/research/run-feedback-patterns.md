# Run feedback patterns: reporting the outcome of sync/ETL runs

Scope: how CLIs, web UIs and IntelliJ Platform plugins tell a user the outcome of a long-running,
idempotent sync, in particular "succeeded, nothing changed" and "succeeded with warnings".
Method: pages fetched on 2026-11-06 and grepped; every quote below was read in the fetched page or source file.
Conventions: **[S]** = secondary source, **UNVERIFIED** = could not confirm at the owning page.
Section 5 is the only opinion; sections 1 to 4 are sourced facts. Where the doc page was JS-only,
the tool's own source code on GitHub is cited instead (that is primary for what the tool prints).

## 1. CLI

### 1.1 How well-known tools report a no-op success

| Tool | No-op wording / behaviour | Exit code | Source |
|---|---|---|---|
| terraform plan | "No changes. Your infrastructure matches the configuration." Variants by mode: refresh-only says "...still matches...", destroy says "No objects need to be destroyed." (source of strings) | default: 0 on success. With `-detailed-exitcode`: 0 = "Succeeded with empty diff (no changes)", 1 = Error, 2 = "Succeeded with non-empty diff (changes present)" | https://developer.hashicorp.com/terraform/cli/commands/plan ; strings in https://github.com/hashicorp/terraform/blob/main/internal/command/jsonformat/plan.go |
| kubectl apply | Per-object line is printed with verb "unchanged" when the computed patch is `{}`, else "configured" (source) | 0 on success; `--warnings-as-errors` = "Treat warnings received from the server as errors and exit with a non-zero exit code" | https://github.com/kubernetes/kubectl/blob/master/pkg/cmd/apply/apply.go (search `ToPrinter("unchanged")`) ; https://kubernetes.io/docs/reference/kubectl/generated/kubectl_apply/ |
| git merge / pull | "Already up to date." (docs: merge "will exit early with the message") | 0 | https://git-scm.com/docs/git-merge |
| Flyway migrate | Log line "Schema <name> is up to date. No migration necessary." (source) | not documented on the command page: UNVERIFIED | https://github.com/flyway/flyway/blob/main/flyway-core/src/main/java/org/flywaydb/core/internal/command/DbMigrate.java ; https://documentation.red-gate.com/flyway/reference/commands/migrate |
| rsync | Exit values: 0 Success; 23 "Partial transfer due to error"; 24 "Partial transfer due to vanished source files". A partial result is thus a distinct non-zero code. What rsync prints when nothing changed: UNVERIFIED | 0 / 23 / 24 | https://download.samba.org/pub/rsync/rsync.1 (section EXIT VALUES) |
| git diff --exit-code | "exits with 1 if there were differences and 0 means no differences" (diff(1) convention) | 0 / 1 | https://git-scm.com/docs/git-diff |
| grep | "0 if a line is selected, 1 if no lines were selected, and 2 if an error occurred" (no match is not an error, but is distinct) | 0 / 1 / 2 | https://man7.org/linux/man-pages/man1/grep.1.html |
| pytest | Exit code 5: "No tests were collected"; exit code 6: "Maximum number of warnings exceeded (see --max-warnings)". Collecting nothing is its own code, not 0. | 0..6 | https://docs.pytest.org/en/stable/reference/exit-codes.html |
| dbt (core CLI) | Exit 0 = "completed without error", 1 = handled error (run completed, some models may be skipped), 2 = unhandled error (ctrl-c, network). Warning "--select criteria that selects no resources" exists and is promoted to an error by `--warn-error` | 0 / 1 / 2 | https://docs.getdbt.com/reference/exit-codes ; https://docs.getdbt.com/reference/global-configs/warnings |
| Renovate | Opt-in `exitCodeForErrors`: 0 = success or a "repository disabled/archived/empty" result ("not that the run failed"), 1 = error logged, 2 = config unparsable, 3..8 = system/platform/config/temporary/external-host/unknown. Code is always logged in the `Repository finished` message. Log levels DEBUG, INFO, WARN, ERROR, FATAL; "look for WARN or ERROR logs". | see left | https://docs.renovatebot.com/troubleshooting/ ; https://github.com/renovatebot/renovate/blob/main/docs/usage/self-hosted-configuration.md (`exitCodeForErrors`) |

Not verified: Liquibase wording, Dependabot logs, Meltano run output, git fetch silence when nothing is new (all UNVERIFIED, not fetched).

### 1.2 ETL frameworks: what "zero records" looks like

- Singer spec: messages (RECORD/STATE/SCHEMA) go to stdout, logs to stderr, "A streamer exits with a zero exit code on success, non-zero on failure." STATE messages "contain the state that the Tap wishes to persist." No warning level in the exit code. https://github.com/singer-io/getting-started/blob/master/docs/SPEC.md
- Airbyte protocol: actors emit AirbyteLogMessage (levels include WARN) and AirbyteTraceMessage ("errors or estimates") alongside records and state. https://docs.airbyte.com/platform/understanding-airbyte/airbyte-protocol
- dlt: `pipeline.run()` returns `load_info` with "a list of loaded packages ... state ... jobs"; failure raises `PipelineStepFailed`. https://dlthub.com/docs/running-in-production/running . In dlt's own tests a run with no data is annotated "no data produced - no state change - no load packages" (https://github.com/dlt-hub/dlt/blob/devel/tests/extract/test_incremental.py), i.e. no-op is an empty `load_packages`, not a flag. (Test comment, treat as code evidence, not a documented contract.)

### 1.3 General guidance: Command Line Interface Guidelines (https://clig.dev/)

Quotes verified on the page:
- "Return zero exit code on success, non-zero on failure." "Map the non-zero exit codes to the most important failure modes."
- "The primary output for your command should go to stdout. Anything that is machine readable should also go to stdout." "Log messages, errors, and so on should all be sent to stderr."
- "Display output on success, but keep it brief." Silence "can make commands appear to be hanging or broken when used by humans"; "It's rare that printing nothing at all is the best default behavior, but it's usually best to err on the side of less."
- "If you change state, tell the user." (explain what happened so the user can model the state); also "Make it easy to see the current state of the system."
- "Print something to the user in <100ms." "Show progress if something takes a long time." "If your program displays no output for a while, it will look broken."
- "If stdout is not an interactive terminal, don't display any animations. This will stop progress bars turning into Christmas trees in CI log output."
- "hiding logs behind progress bars when things go well ... but if there is an error, make sure you print out the logs."
- "Display output as formatted JSON if --json is passed." `--plain` for stable line-oriented output; "-q, --quiet" suppresses "all non-essential output". "Encourage your users to use --plain or --json in scripts to keep output stable."
- Colour: "Use color with intention." Disable when stdout/stderr is not a TTY (check each stream separately), when `NO_COLOR` is set and non-empty, when `TERM=dumb`, or with `--no-color`. NO_COLOR spec: https://no-color.org/
- "Signal-to-noise ratio is crucial"; "Put the most important information at the end of the output."; group repeated errors under one header.

### 1.4 CI friendliness (GitHub Actions)

- Workflow commands `::notice::`, `::warning::`, `::error::` each "creates a ... message and prints the message to the log" and "will create an annotation", optionally with `file`, `line`, `title`. https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-commands
- Step/job status comes only from the process exit code: "GitHub uses the exit code to set the action's check run status, which can be success or failure"; 0 = success, any non-zero = failure. https://docs.github.com/en/actions/how-tos/create-and-publish-actions/set-exit-codes . Inference from the two pages: a `::warning::` annotation alone does not change the step conclusion; surfacing a no-op warning needs the annotation (or summary), not the exit code.
- Job summaries: append GitHub-flavoured Markdown to `$GITHUB_STEP_SUMMARY`; shown on the run summary page "so that someone viewing the result of a workflow run doesn't need to go into the logs"; 1 MiB per step, upload failure "do[es] not affect the overall status"; max 20 step summaries per job. Same page as above.
- The Checks API has a distinct `neutral` conclusion: one of `action_required, cancelled, failure, neutral, success, skipped, stale, timed_out`. https://docs.github.com/en/rest/checks/runs . So GitHub's own model separates "succeeded", "neutral", "skipped" and "cancelled".

### 1.5 Do warnings change the exit code? What tools actually do

No consensus; the dominant pattern is "warnings exit 0 by default, opt-in to fail":
- ESLint: "if ESLint runs and finds no errors (only warnings), it exits with a success exit status"; `--max-warnings n` flips to error status above the threshold. https://eslint.org/docs/latest/use/command-line-interface
- kubectl: `--warnings-as-errors`; server warnings are surfaced on stderr (v1.19+). https://kubernetes.io/blog/2020/09/03/warnings/
- dbt: `--warn-error` / `--warn-error-options` promote warnings; the page warns this may make "your production job ... start failing unexpectedly" after upgrades. https://docs.getdbt.com/reference/global-configs/warnings
- pytest: dedicated code 6 only when a threshold is exceeded. rsync: dedicated codes 23/24 for partial results by default (the opposite default). terraform: code 2 only behind `-detailed-exitcode`.
- Renovate: error taxonomy is opt-in, default is 0/1.

## 2. Web UIs

- Airbyte connection timeline statuses: Succeeded ("extracted 100% of the data and loaded"), Incomplete ("encountered an error, and should resolve itself. ... loaded a subset or none"), Failed ("needs intervention"), Cancelled, Running, Queued. Each sync row shows "x extracted records", "x loaded records", data volume and duration, so zero is representable, but the docs define no separate "no new data" status: UNVERIFIED that the UI marks it specially. https://docs.airbyte.com/platform/cloud/managing-airbyte-cloud/review-connection-timeline
- Airbyte connection status: Healthy / Failed / Running / Paused / Queued; per-stream Synced, Syncing, ... and "time since Airbyte loaded the last record" (clickable for exact datetime). Colour semantics: configuration errors in red, "system errors" in yellow, incl. "warnings from the source, like rate limiting", rate-limit shown as an "informational message" with a countdown. https://docs.airbyte.com/platform/cloud/managing-airbyte-cloud/review-connection-status
- Fivetran: connector list has a "Last synced" column; event types are Action, Error ("disrupting your data syncs"), Sync, Warning ("may need fixing, but is not disrupting your data syncs"); sync events: Successful, Rescheduled, Canceled, Incomplete, Paused, Failed; a successful sync event drills into per-table row counts. https://fivetran.com/docs/using-fivetran/fivetran-dashboard/connectors/status . (Table in the fetched page has duplicated descriptions for some rows: treat per-row meaning of "Incomplete" and "Paused" as UNVERIFIED.)
- dbt platform: node statuses in run logs include Success, Reused, Failed, Warning, Running, Skipped, **No-op** (https://docs.getdbt.com/docs/deploy/run-visibility). A scheduled job using `state:modified` can complete "successfully with zero models built when no changes are detected" (https://docs.getdbt.com/docs/deploy/deploy-jobs). Notification "Warns" option fires on warning-level log lines "not the job's overall run status. A job that shows 'success' ... can still trigger a warn notification" (https://docs.getdbt.com/docs/deploy/job-notifications). That is the same "success + warnings" split we need.
- GitHub Actions run page: annotations + job summary (see 1.4); checks conclusion set includes `neutral`/`skipped`.
- Grafana alerting, the closest "did not look vs looked and found nothing" precedent: "No Data state occurs when the alert rule query runs successfully but returns no data points. Error state occurs when the alert rule fails to evaluate". Behaviour for both is user-configurable (Alerting, Normal, Keep last state). https://grafana.com/docs/grafana/latest/alerting/fundamentals/alert-rule-evaluation/nodata-and-error-states/
- Prometheus: the synthetic `up` series is "1 if the instance is healthy, i.e. reachable, or 0 if the scrape failed", independent of what data came back. https://prometheus.io/docs/concepts/jobs_instances/

### 2.1 Accessibility of status messages

- WCAG 2.2 SC 4.1.3 Status Messages (Level AA): "status messages can be programmatically determined through role or properties such that they can be presented to the user by assistive technologies without receiving focus." Its definition covers messages about "success or results of an action, ... waiting state, ... progress ... or ... errors". The Understanding doc names zero results explicitly: "'Searching...', '18 results returned' or 'No results returned' would be status updates if they do not take focus". https://www.w3.org/WAI/WCAG22/Understanding/status-messages.html
- Technique ARIA22: add `role="status"` (implicit aria-live polite); add explicit `aria-atomic="true"` because support is inconsistent: `<div role="status" aria-atomic="true">5 results returned.</div>`. https://www.w3.org/WAI/WCAG22/Techniques/aria/ARIA22 . Technique ARIA19: `role=alert` is equivalent to `aria-live=assertive`. https://www.w3.org/WAI/WCAG22/Techniques/aria/ARIA19
- WAI-ARIA 1.2: status is "advisory information for the user but is not important enough to justify an alert"; alert is an assertive live region, implicit aria-atomic true, and authors "SHOULD NOT require users to close an alert". https://www.w3.org/TR/wai-aria-1.2/
- WCAG 2.2 SC 1.4.1 Use of Color (Level A): "Color is not used as the only visual means of conveying information, indicating an action, prompting a response, or distinguishing a visual element." https://www.w3.org/WAI/WCAG22/Understanding/use-of-color.html . Practical consequence: a status needs text (and ideally an icon shape) as well as a colour.

### 2.2 GraphQL subscription vs polling

- graphql.org only describes the mechanism: subscriptions are "long-lived requests", transport unspecified ("WebSockets or server-sent events"), typically "backed by a separate pub/sub system". No polling guidance. https://graphql.org/learn/subscriptions/
- Vendor guidance (Apollo Client docs, not the GraphQL spec): "In the majority of cases, your client should _not_ use subscriptions to stay up to date ... you should poll intermittently with queries"; subscriptions suit "small, incremental changes to large objects" and "low-latency, real-time updates". https://github.com/apollographql/apollo-client/blob/main/docs/source/data/subscriptions.mdx . Whether a progress stream for a run counts as "low-latency" is a judgement call (section 5).

## 3. IntelliJ Platform

### 3.1 Which notification surface (UI guidelines)

- Choose by two factors: is user action required (immediately / not immediately / no) and the context. "Action is not required to proceed: use a notification balloon in any context except dialogs." Action required immediately: alert; not immediately: banner in editor/tool window/dialog, otherwise balloon. https://plugins.jetbrains.com/docs/intellij/notification-types.html
- Balloon kinds: **timeline** = "Use for showing results of long processes, automatic configuration, or actions without context"; **suggestion** = ask for input/configuration. "Show result of a potentially long process: use a timeline notification." Timed = 10 seconds, default for timeline; sticky = until the user acts, default for suggestions. https://plugins.jetbrains.com/docs/intellij/balloon.html
- Severity: Error "critical event or state that might disrupt the user experience"; Warning "might slow down the user's work or require an action to fix the project or IDE settings"; Information "in all other cases". Prefer a plugin/functionality icon over the generic Info icon. (balloon.html above)
- Wording: "Write short and clear"; sentence case for title and body; title "describe[s] the event and the context"; body gives cause, consequences, what is affected. Title-only if it fits one line. "Only the first two lines of the body text are visible by default": put the most important information first. Max two actions preferred (extra go under More). "If the notification reports an error or warning, always provide an action to help users fix the problem", or explain the fix in the body. Informational notifications that may repeat get a "Don't show again" action. (balloon.html)
- Group naming: complete "Notifications in this group notify the user about..."; no words "notification"/"group"; for error groups do not use a verb (e.g. "Debugger errors"). (balloon.html)
- SDK mechanics: declare `<notificationGroup id=... displayType="BALLOON"|"STICKY_BALLOON"|"TOOL_WINDOW"|"NONE">` via `com.intellij.notificationGroup`; `Notification(groupId, title, content, NotificationType.INFORMATION|WARNING|ERROR).addAction(NotificationAction.createSimpleExpiring(...)).notify(project)`. Balloons also land in the Notifications tool window (Timeline) unless `isLogByDefault=false`; `displayType="NONE"` logs without a popup. `NotificationGroup` and `Notifications.Bus.notify` are described as obsolete. https://plugins.jetbrains.com/docs/intellij/notification-balloons.html
- **"Nothing happened" precedent**: the SDK example for tool-window notifications is Find in Files: "When there are no matches, a notification balloon is shown", anchored to the tool window icon (`displayType="TOOL_WINDOW"`, `toolWindowId`); auto-dismissed on key press or click; "title should be as short as possible"; at most one action. Same page as above. Generic guidance for modal avoidance: "avoiding the use of modal message boxes" in favour of non-modal options. https://plugins.jetbrains.com/docs/intellij/informing-users.html

### 3.2 Background tasks and progress

- Progress API: `Task.Backgroundable(project, "Synchronizing data", true)` with `.setCancelText("Stop loading").queue()`; runs on a background thread with modal, non-modal ("visible in the status bar") or invisible progress. Plugins targeting 2024.1+ "should use Kotlin coroutines". Report via `ProgressIndicator.setText2()` (details under the bar), `setFraction()` (0.0..1.0, only for determinate), `setIndeterminate()`; call `checkCanceled()` often; never swallow `ProcessCanceledException`. https://plugins.jetbrains.com/docs/intellij/background-processes.html
- Completion callbacks of `Task` (`onSuccess`, `onCancel`, `onThrowable`, `onFinished`) are documented in source as "invoked on AWT dispatch thread"; default `onThrowable` does `LOG.error(error)`, so override it to report failures yourself. https://github.com/JetBrains/intellij-community/blob/master/platform/core-api/src/com/intellij/openapi/progress/Task.java . Threading consequence: report intermediate progress from the background thread via the indicator; show the final notification from `onSuccess/onCancel/onThrowable` (EDT). Threading overview: https://plugins.jetbrains.com/docs/intellij/threading-model.html (EDT does UI; long work belongs on background threads). Whether `Notification.notify` is safe from any thread: UNVERIFIED.
- Progress indicator UX rules: "Show for operations that last more than 1 second. Do not show for shorter operations. Remove the indicator after an operation is completed." Progress bar for "background or system operations"; loader for local/inline. https://plugins.jetbrains.com/docs/intellij/progress-indicators.html
- Progress bar: determinate if duration known else indeterminate (switch when it becomes known); process name in continuous verb form with ellipsis; details on one line, e.g. "Uploading file 3 of 10"; round remaining time to 1, 2, 3, 5, 10, 15, 20, 30 ("About 10 minutes left"); Cancel button if safely interruptible, named **Stop** if interrupting "does not restore the system to its previous state"; "Hide the progress bar as soon as the process completes." https://plugins.jetbrains.com/docs/intellij/progress-bar.html
- Progress text: sentence case, do not animate the ellipsis, no filler like "Please wait", use work units (step, file, count, percent) when time is unpredictable. https://plugins.jetbrains.com/docs/intellij/progress-text.html
- Status bar widgets "should be used only for information or settings that are relevant enough to be 'always' shown" (e.g. current VCS branch), so a per-run result belongs in a notification, optionally a "last sync" widget. https://plugins.jetbrains.com/docs/intellij/status-bar-widgets.html

## 4. Cross-cutting observations (derived from the above, still not a recommendation)

1. Every mature tool that cares about no-ops gives it its own wording and, where scripts matter, its own signal (terraform 0/2, git diff 0/1, grep 0/1, pytest 5). None of them uses silence.
2. "Looked and found nothing" is kept apart from "could not look": Grafana No Data vs Error, Prometheus `up`, pytest 5, dbt "selects no resources" warning.
3. Warnings default to exit 0 in the tools surveyed (ESLint, kubectl, dbt) with an opt-in flag; rsync and terraform show the alternative of a distinct non-zero code for partial results.
4. Each channel has an idiom for a transient result (CLI last line, web `role=status`, IDE timeline balloon) and a persistent one (JSON/summary file, run history row, Notifications tool window).

## 5. YOUR RECOMMENDATION for Binocular (opinion, not sourced fact)

### 5.1 Outcome model (core)

Keep the five outcomes distinct and orthogonal to the warning list:
`SUCCEEDED` (with `changed: true|false`), `SUCCEEDED_WITH_WARNINGS`, `FAILED`, `CANCELLED`. "No changes" is `SUCCEEDED` + `noChanges=true`, only legal when `itemsExamined > 0`. If the range is empty or `itemsExamined == 0`, the core must itself add an explicit warning ("examined 0 commits on branch X; check branch name and token scope"), because that is the "did not look" case (Grafana/pytest precedent). Any warning promotes the status to `SUCCEEDED_WITH_WARNINGS`; `noChanges` is still shown beside it.
Severity map used by all channels: info = changed or no changes; warning = warnings present (throttled, partial, zero examined); error = failed; neutral = cancelled.

### 5.2 Message text (one canonical template, channel adapters reuse it)

- Changed: `origin/main: 42 new commits indexed (range a1b2c3d..e4f5a6b). Appended: 42 commits, 130 file changes.`
- No changes: `origin/main: no changes. Examined 0 new of 1,284 known commits (up to e4f5a6b); everything is already indexed.` Always include range, examined count and "already indexed" so it cannot be read as "did not look".
- Warning: `origin/main: indexed 40 commits with 2 warnings. GitHub rate limit reached, issues 1-500 of 1,200 fetched; run again after 14:05.` (cause, consequence, what is affected, mirroring JetBrains body guidance.)
- Failed: `origin/main: failed: GitHub returned 401 for owner/repo. Check the token (BINOCULAR_GITHUB_TOKEN).` Cancelled: `origin/main: cancelled after 12 of 40 commits; indexed data is consistent up to a1b2c3d.` (Only if the core can guarantee that last clause.)

### 5.3 CLI

- Human output to stderr as progress/log lines (TTY only: single updating line; non-TTY: plain lines, no animation), final one-line-per-source summary on stdout, `--json` emits the full run summary (outcome, noChanges, range, counts by kind, warnings[]) on stdout, `--quiet` prints only warnings and errors. Colour only on TTY, honour `NO_COLOR`/`--no-color`; every colour paired with a word (`ok`, `no changes`, `warn`, `failed`).
- Exit codes: `0` succeeded (including no changes AND warnings), `1` failed, `2` usage/config error, `130` cancelled by SIGINT (shell convention; not verified in a cited source). Opt-in `--fail-on-warnings` returns `3` when status is `SUCCEEDED_WITH_WARNINGS` (ESLint/kubectl/dbt precedent). Do not use a non-zero code for "no changes" by default: it would break cron/CI; scripts that care read `noChanges` from `--json` (optionally later a `--detailed-exitcode` à la terraform, only if requested).
- CI: when `GITHUB_ACTIONS=true`, additionally print `::warning title=Binocular::<text>` per warning and `::notice::` for the no-changes line, and append the Markdown summary to `$GITHUB_STEP_SUMMARY`. Warnings then show as annotations without failing the job.

### 5.4 Web UI (GraphQL)

- Run row/card: status badge with text + icon (not colour alone), "Last run <time>", "Last change <time>", and the same sentence from 5.2. The no-change state gets neutral styling and its own label "No changes", never a plain green "Succeeded". Warnings are an expandable list under the badge, count in the badge ("Succeeded with 2 warnings").
- Live region: one visually present `role="status" aria-atomic="true"` element carrying the final sentence; progress as `<progress>`/`role=progressbar` updated at a throttled rate (not announced every tick); use `role="alert"` only for FAILED.
- Transport: use a subscription for the single active run's progress events (push, low latency, small increments), and a plain query (poll with backoff, or refetch on subscription close) for the run history and the final summary, so a missed event or reconnect cannot lose the outcome. Rationale rests on the Apollo guidance in 2.2 plus the fact that the summary is persisted; the GraphQL spec itself gives no recommendation.

### 5.5 IntelliJ plugin

- Run as `Task.Backgroundable(project, "Indexing repository", true)` with cancel text "Stop indexing" (interruption leaves data in an intermediate state unless proven otherwise, so name it Stop per the progress-bar guidance); `setText2("Commit 120 of 340")` or indeterminate with a counter; no status-bar widget for the run itself (optionally a small "last indexed" widget).
- Result notification (timeline balloon, group id "Repository indexing", group displayType BALLOON, logged in the Notifications tool window): changed = INFORMATION, title "Repository indexed", body = changed sentence; no changes = INFORMATION, title "Repository already up to date", body = no-change sentence (first two lines carry range + counts), action "Show run details"; warnings = WARNING, title "Repository indexed with warnings", body leads with the most severe warning, action "Show details" and a fix action where one exists (e.g. "Open token settings"); failed = ERROR, always with a fix/details action; cancelled = INFORMATION, short.
- Make the warning/no-change-from-zero-examined case STICKY_BALLOON-like only if it needs user input; otherwise timed (10 s) plus the persisted log entry. Add "Don't show again" only to the plain "no changes" notification if scheduled runs make it frequent.
- Threading: update the indicator from the background thread; raise the result notification from `onSuccess`/`onCancel`/`onThrowable` (EDT, per Task source); override `onThrowable` so that failures become the ERROR notification instead of an IDE internal-error report.

### 5.6 Open questions for the team

1. Is `130` acceptable, or should cancelled also be `1`? (No cited tool settles this; dbt uses 2 for ctrl-c, rsync 20.)
2. Should "zero examined" be a core warning (recommended) or a `FAILED` for incremental runs on a known-good source?
3. Should the suppressed-by-default "no changes" balloon in the IDE be shown for scheduled runs at all? (JetBrains: "Don't show again" for frequent informational messages.)
