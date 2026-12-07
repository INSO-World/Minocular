# driving/cli

`driving/cli` starts, cancels and follows Indexing Runs from the command line. The CLI only parses arguments and shows results.

## Responsible for

- Parsing the command line and calling the inbound ports that start, cancel and follow an Indexing Run ([`use-cases.md`](../../docs/architecture/use-cases.md), section "Inbound use cases").
- Showing the result of a run, and ending the process with the exit code of the run.

## Not responsible for

- Rules. Each rule belongs to `core`, for example the rule that rejects a run with another Index window ([`indexing.md`](../../docs/architecture/domains/indexing.md)).
- Scheduling. An external scheduler starts the CLI ([`context.md`](../../docs/architecture/context.md)).

## How it fits in

- `driving/cli` calls the inbound ports of `core` and reads the run snapshot through the read ports ([`modules.md`](../../docs/architecture/modules.md)).
- `driving/cli` depends only on `core`, and the rule `enforce-layer-rules` in `driving/pom.xml` enforces the limit.
- `app` runs the commands of the CLI.
- `driving/cli` parses the commands and the flags with the library picocli ([ADR 0010](../../docs/adr/0010-graphql-engine-and-cli-parser.md), decision 2).

## Where the code goes

Goes in `driving/cli`:

- A command-line flag.
- An exit code.
- The layout of the output, for example `--json`.
- A configuration property that only `driving/cli` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `driving/cli`:

- The rule for when a run is rejected belongs in `core`, domain area `indexing`.

### Exit codes

Decision (Product Owner, 2026-12-02):

| Code | Meaning |
|---|---|
| 0 | The run or the serve succeeded. |
| 1 | The run failed, or a Provider call ended the run. |
| 2 | A usage or configuration error. |
| 3 | The run succeeded with warnings, and the caller passed `--fail-on-warnings`. |
| 4 | `AlreadyActive`: another run holds the lease of the Project ([`indexing.md`](../../docs/architecture/domains/indexing.md), invariant 4). |
| 130 | An interrupt (SIGINT) cancelled the run. |

- Each exit code maps to the outcome of a run or of the call. No exit code maps to a domain term.
- "No changes" is an outcome of the Run summary, not a warning, and exits `0`.
- Decision (Product Owner, 2026-12-07, issue #7): the outcome `UnknownProject` of `StartIndexingRun` exits `2` ([`use-cases.md`](../../docs/architecture/use-cases.md), row "Start an Indexing Run"). The CLI writes a warning to stderr that names the id of the Project. Example: `binocular index --project shop` writes `warning: the Project configuration holds no Project with the id shop`.

### Commands and flags

Decision (Product Owner, 2026-12-02): the CLI has four commands.

- `binocular index [--kinds vcs,its,ci] [--full] [--project <id>]` starts an Indexing Run. `--kinds` limits the run to the named Source kinds; without it the run reads every Source of the Project. `--full` requests a full run; without it the run is incremental and reads from the Checkpoint of each Source ([`vision.md`](../../docs/project/vision.md), constraint C2; `CONTEXT.md`, Run mode).
- `binocular rebuild [--project <id>]` recomputes the projections from the stored Facts, with no Indexing Run ([`indexing.md`](../../docs/architecture/domains/indexing.md), section "Rebuild").
- `binocular source test <source-id>` calls the `testConnection` of one Source and reports the outcome ([`ports.md`](../../docs/architecture/ports.md), Source ports).
- `binocular serve` starts the HTTP process: the Legacy mount and, from v2.0, the designed query contract.

`--quiet` and `--json` change only how the CLI shows a run. The summary of the Run summary goes to stdout; progress lines go to stderr, so `--json` on stdout stays machine-readable (`docs/research/run-feedback-patterns.md`, section 5.3).

```text
$ binocular index --project binocular          # exit 0; progress on stderr, summary on stdout
Indexing binocular: vcs 1,204 commits, its 256 issues, ci 1,747 runs   (stderr)
binocular: changed, 2,117 Facts, 0 skipped items                        (stdout)
$ binocular index --project binocular          # a second terminal starts a run
binocular: another run holds the lease of this Project                  (exit 4)
$ binocular rebuild --project binocular        # recompute projections, exit 0
$ binocular source test binocular-issues       # testConnection, exit 0 or 1
$ binocular serve                              # Legacy mount until SIGINT, exit 0
```

### Commands after v1.0

The names below stay provisional until the Index window ships ([ADR 0005](../../docs/adr/0005-index-window-and-reset.md), [`vision.md`](../../docs/project/vision.md), constraint C2).

- `index --since <date>` and `index --until <date>` request an Index window. `<date>` is a UTC calendar date such as `2024-01-01`, or a full ISO instant ([ADR 0005](../../docs/adr/0005-index-window-and-reset.md)).
- `index --all-history` requests all history as the Index window ([ADR 0005](../../docs/adr/0005-index-window-and-reset.md)).
- `index --reset <code>` presents the Reset code from a `WindowMismatch` ([ADR 0005](../../docs/adr/0005-index-window-and-reset.md), Reset step 3).
- Undecided, settled by D6: the name of the command that exports a portable database file ([ADR 0006](../../docs/adr/0006-pseudonymization-layer.md)).
- Undecided, settled by D6: the name of the command that generates a Pseudonymization key ([ADR 0006](../../docs/adr/0006-pseudonymization-layer.md)).
- Undecided, settled by D6: the name of the command that writes the Legacy export of one Project to a file from v1.1 ([`vision.md`](../../docs/project/vision.md), goal G9). `app` runs the command, and the command calls `driving/legacy`.

## Build and test

`mvn -pl driving/cli test` runs the tests. Most of the surface is exit codes and output flags. Keep the commands thin and put the behaviour in `core`.

## Read next

- [`use-cases.md`](../../docs/architecture/use-cases.md): the inbound ports that the CLI calls.
- [`indexing.md`](../../docs/architecture/domains/indexing.md): how an Indexing Run starts, resumes, ends and resets.
- [`ADR 0005`](../../docs/adr/0005-index-window-and-reset.md): the Index window and the Reset.
- [`ADR 0006`](../../docs/adr/0006-pseudonymization-layer.md): the Pseudonymization commands.
- [`kickoff.md`](../../docs/project/kickoff.md): item D6, the CLI sketch.
