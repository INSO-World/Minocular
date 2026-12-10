---
status: accepted
---

# Error model: sealed results for expected outcomes, exceptions for failures

Every port signature of `core` shows how a call can end, so the error model must be fixed before the first port compiles (kickoff item D9 of [`kickoff.md`](../project/kickoff.md)). [`ports.md`](../architecture/ports.md) already treats the outcomes of a call to a Provider as values, and [ADR 0005](./0005-index-window-and-reset.md) already returns `WindowMismatch` from a rejected run. This ADR makes that practice the general rule.

## Decision

Decision (Product Owner, 2026-11-23): `core` sorts every way a call can end into one of three kinds, and each kind has one form.

| # | Kind | Example | Form in `core` | Who acts on it |
|---|---|---|---|---|
| 1 | An expected outcome of an inbound use case | `WindowMismatch` ([ADR 0005](./0005-index-window-and-reset.md)); a second run while a run of the Project is active ([`indexing.md`](../architecture/domains/indexing.md), section "Invariants", invariant 4) | The use case returns a value of a `sealed interface`. Each outcome is one subtype, and the success is one subtype. | The driving adapter maps every subtype with an exhaustive `when`: `cli` to an exit code (kickoff item D6), `graphql` to a GraphQL error, `mcp` to an MCP error. The compiler rejects a `when` that misses a subtype. |
| 2 | An outcome of a call to a Provider that `core` understands | Throttled until 2026-11-23T14:05Z; Unauthorized; Unavailable | The outbound port returns a value of a `sealed interface` that `core` defines; `indexer/http` produces the value ([`ports.md`](../architecture/ports.md), "Call outcomes are values, not a port"). | `core` reacts as [`indexing.md`](../architecture/domains/indexing.md), section "Reaction to a Call outcome", states, and records a warning in the run snapshot. |
| 3 | A failure that no caller can repair | The store reports a full disk or a lost connection; a broken invariant, such as a Checkpoint that would move backwards | An exception. `core` checks its own invariants with `require` and `check`, which throw. A store adapter lets the exception of its driver propagate. | Only the outermost boundary of `StartIndexingRunUseCase` and of `RebuildProjectionsUseCase` catches the exception: the use case finishes the Indexing Run or the Rebuild on its own in `RunRegistry` as Failed with the reason, and throws the exception again. When the finish fails as well, the Run lease of the Indexing Run or the Rebuild expires, and the next start of an Indexing Run or of a Rebuild on its own of the Project marks the Indexing Run or the Rebuild Interrupted ([ADR 0002](./0002-append-only-facts-with-core-projections.md), amendments "concept review" and "projections after the run"). No other code in `core` catches the exception. The next run continues from the Checkpoints, because the append of the Facts and the Checkpoint of a batch is atomic, so a failed append leaves nothing half-written. A failed Rebuild leaves the Rebuild marker unchanged, so the next Rebuild recomputes the entities of the failed Rebuild ([ADR 0002](./0002-append-only-facts-with-core-projections.md), amendment "projections after the run"). |

Rules:

1. A port or a use case of `core` must not throw for an outcome of row 1 or row 2.
2. A store port returns no failure value: a store failure is an exception (row 3). The outcomes `AlreadyActive` and `WindowMismatch` of `RunRegistry` are expected outcomes of row 1, not failures.
3. `core` uses plain `sealed interface` types. `core` must not use `kotlin.Result`, because the error side of `kotlin.Result` is always a `Throwable`, and must not use a library such as Arrow, because `enforce-core-purity` in `core/pom.xml` bans the compile dependency.
4. The types in the signature of a result live in the `domain` package of their domain area (rule 2 of the layer rules in [`core/README.md`](../../core/README.md)).

## Considered options

- **Rejected: a failure value for every store call, such as `StoreUnavailable`.** Every use case would pass the value on, and no use case can repair a full disk; the atomic append already makes the exception safe.
- **Rejected: exceptions for the outcomes of row 1 and row 2.** A thrown `WindowMismatch` is invisible in the signature, so a driving adapter that forgets the exit code still compiles.

## Consequences

- Adding a subtype to a result breaks the compile of every driving adapter that maps the result. That is intended: the driving adapter must decide the exit code or error of the new outcome.
- The contract suites in `core-testkit` test the outcomes of row 2 as values and the failures of row 3 with `assertThrows`.

## Amendment (2026-11-30, start returns after the begin)

Decision (Product Owner, 2026-11-30): `StartIndexingRun` returns the answer of the begin, and the Indexing Run goes on after the return. `StartIndexingRunUseCase` runs the reading and the Rebuild on a `java.util.concurrent.Executor` that `app` passes to its constructor. The exception that row 3 throws again ends in the `Executor`, and no caller of `StartIndexingRun` receives the exception. The CLI polls the run snapshot until the Indexing Run ends. Changed on 2026-12-02 by [ADR 0009](./0009-tech-stack.md), decision 5: `StartIndexingRunUseCase` runs the reading and the Rebuild in coroutines, on a dispatcher that `core` makes from the `Executor`. The exception that row 3 throws again therefore never reaches the `Executor`. Without a `CoroutineExceptionHandler` in the coroutine context, the exception ends in the uncaught-exception handler of the thread of the `Executor` that runs the coroutine. Undecided: whether `RebuildProjections` returns after its begin too; the first use case class of `RebuildProjections` settles the question.

## Amendment (2026-12-09, a cancelled coroutine of an Indexing Run)

Decision (Product Owner, 2026-12-09, issue #7, review of pull request 13): row 3 does not apply when the coroutine of an Indexing Run is cancelled. When the coroutine of an Indexing Run is cancelled, the outermost boundary of `StartIndexingRunUseCase` finishes nothing and throws the `CancellationException` again. Once the Run lease of the Indexing Run has expired, the next begin of an Indexing Run or of a Rebuild on its own of the Project marks the Indexing Run Interrupted, as when the process of the Indexing Run dies (`CONTEXT.md`, Interruption). A `CancellationException` that a port throws while the coroutine of the Indexing Run is active is a failure of row 3: `StartIndexingRunUseCase` finishes the Indexing Run as Failed with the reason and throws the exception again. Example: `app` shuts down the `ExecutorService` that `app` passes to `StartIndexingRunUseCase` while an Indexing Run reads. The `ExecutorService` rejects each later step of each coroutine of the Indexing Run, and `kotlinx-coroutines` cancels the coroutine of each rejected step (`Executor.asCoroutineDispatcher`). Before the amendment of 2026-12-09, `StartIndexingRunUseCase` finished such an Indexing Run as Failed with a `CancellationException` as the reason, which names no failure. Undecided: whether a cancelled coroutine of a Rebuild on its own also finishes nothing; the first use case class of `RebuildProjections` settles the question.

## Amendment (2026-12-10, a Call outcome of a connection test)

Decision (Product Owner, 2026-12-10, issue #8): the column "Who acts on it" of row 2, and the reactions of [`indexing.md`](../architecture/domains/indexing.md), section "Reaction to a Call outcome", apply only to a Call outcome that a Source port returns during an Indexing Run. Outside an Indexing Run, `core` does not wait for a Throttled answer, does not call the Source port again after an Unavailable answer, and records no warning in a run snapshot. Example: the inbound port `TestSource` starts no Indexing Run, so `TestSource` returns the Call outcome of its connection test in its result ([`use-cases.md`](../architecture/use-cases.md), row "Test a Source's connection").
