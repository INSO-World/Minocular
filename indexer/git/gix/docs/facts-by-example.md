# Facts by example: gix

This page follows one Commit from a git repository to the Facts in the store. The page adds no rule. [`recording.md`](../../../../docs/architecture/domains/recording.md) owns the rules, and [`CONTEXT.md`](../../../../CONTEXT.md) owns the words.

A Fact states one value of one attribute of one entity from one point in time. A stored Fact never changes. A new value becomes a new Fact, and the earlier Fact stays.

## The example

The Project P has the VCS Source V. On 2026-11-19 the user `alice` writes one Commit in the repository of V. The Indexing Run R7 reads V on 2026-11-20T10:00Z. [`domain-model.md`](../../../../docs/architecture/domain-model.md), section "Worked example", also uses the Commit `abc123`.

## What git stores

git stores the Commit as one object. The command `git cat-file -p abc123` prints the object. The page calls the Commit `abc123`, as `domain-model.md` does. A real hash has 40 hexadecimal characters.

```text
tree 11a192121f54503209fb2d71f4adb00107f12718
author Alice <alice@example.org> 1795096800 +0100
committer Alice <alice@example.org> 1795096800 +0100

fixes #12
```

The number `1795096800` counts the seconds since 1970-01-01T00:00:00Z. The number is the point in time 2026-11-19T14:00:00Z. The text `+0100` is the UTC offset of `alice`.

`gix` reads the object from the repository. The page shows the input of `gix` and the Facts of the store. The page does not show the types of the code.

## The Facts of the run R7

The run R7 stores the Facts below, among others. Each row shows the eight fields of a Fact ([`recording.md`](../../../../docs/architecture/domains/recording.md), section "The fields of a Fact").

| Source | Entity | Attribute | Value | From | Reported or observed | Provider's own id | Run |
|---|---|---|---|---|---|---|---|
| V | Commit `abc123` | message | `fixes #12` | 2026-11-19T14:00:00.000Z | Reported | `abc123` | R7 |
| V | Commit `abc123` | author name | `Alice` | 2026-11-19T14:00:00.000Z | Reported | `abc123` | R7 |
| V | Commit `abc123` | author email | `alice@example.org` | 2026-11-19T14:00:00.000Z | Reported | `abc123` | R7 |
| V | Commit `abc123` | author date | `2026-11-19T14:00:00.000Z` | 2026-11-19T14:00:00.000Z | Reported | `abc123` | R7 |
| V | Commit `abc123` | author UTC offset | `+01:00` | 2026-11-19T14:00:00.000Z | Reported | `abc123` | R7 |
| V | Ref `main` | points at | Commit `abc123` | 2026-11-20T10:00Z | Observed | none | R7 |
| V | Commit `abc123` | web URL | `https://github.com/INSO-World/Binocular/commit/abc123` | 2026-11-19T14:00:00.000Z | Observed | none | R7 |

The Commit has four more Facts for the committer: the name, the email, the date and the UTC offset. The File changes of the Commit have Facts too ([`vcs.md`](../../../../docs/architecture/domains/vcs.md), section "Commit, File, File change and Blob").

The `web URL` of a Commit is no line of the git object; `core` computes it from the web URL of V and the hash of the Commit, so the Fact is Observed and carries no Provider's own id, as the Fact of a Ref ([`vcs.md`](../../../../docs/architecture/domains/vcs.md), section "Web URL of a Commit and a File"; [ADR 0011](../../../../docs/adr/0011-canonical-attribute-names-for-the-missing-fields.md), Proposal, LEG-2).

Every Fact of a Commit holds from the committer date, also the Fact of the author date. In the example the two dates are equal ([`vcs.md`](../../../../docs/architecture/domains/vcs.md), point 6, shows a Commit where the dates differ).

## Where each field comes from

| Field | In the example | Comes from |
|---|---|---|
| Source | V | The configuration of the Project. The Source id of V. |
| Entity | Commit `abc123` | The hash of the Commit. For a Ref, the Source and the name of the Ref. |
| Attribute | `author email` | The line of the object. The `author` line gives the author name, the author email, the author date and the author UTC offset. |
| Value | `alice@example.org` | The text of the line. The number `1795096800` gives the date in UTC. The text `+0100` gives the UTC offset `+01:00`. |
| From | 2026-11-19T14:00:00.000Z | The committer date of the Commit, in UTC. |
| Reported or observed | Reported | git states each value inside the Commit. git states no time for the move of a Ref, so a Ref gets an Observed fact from the time of the observation. |
| Provider's own id | `abc123` | The hash of the Commit, because the Commit is the statement. A Fact of a Ref has none. |
| Run | R7 | The Indexing Run that first records the Fact. |

## The next run

On 2026-11-20 `alice` writes the Commit `def456` on top of `abc123` and pushes `main`. The incremental run R8 reads V on 2026-11-21T10:00Z.

| # | Statement that R8 reads | What the store does |
|---|---|---|
| 1 | The Walk of `main` starts at `def456` and stops at the Checkpoint of `main`, the Commit `abc123`. The Commit `def456` has the message `add login test` and the committer date 2026-11-20T09:30:00.000Z. | The store appends the Facts of `def456`, such as (V, Commit `def456`, message, `add login test`, 2026-11-20T09:30:00.000Z, Reported, `def456`). |
| 2 | `main` points at the Commit `def456`. | The store appends (V, Ref `main`, points at, Commit `def456`, 2026-11-21T10:00Z, Observed). The Fact (V, Ref `main`, points at, Commit `abc123`, 2026-11-20T10:00Z, Observed) stays. |
| 3 | A later full run reads the Commit `abc123` again, with the message `fixes #12`. | The store appends nothing, because the store holds each Fact identity of `abc123` ([`recording.md`](../../../../docs/architecture/domains/recording.md), section "Fact identity", row 2). |

After R8, `core` derives the Current state: `main` points at `def456`. The Facts of `main` in time order give the history. `main` pointed at `abc123` from 2026-11-20T10:00Z and points at `def456` from 2026-11-21T10:00Z. Known limit: two moves of `main` between two runs leave one Fact ([`vcs.md`](../../../../docs/architecture/domains/vcs.md), section "Ref and Reachable Commit").

## What does not become a Fact

[`recording.md`](../../../../docs/architecture/domains/recording.md), invariant 12, lists the values that are never Facts. For a Commit, `core` derives each of them:

- The diff hunks of a File change. `core` computes them from the two Blobs ([`vcs.md`](../../../../docs/architecture/domains/vcs.md), point 5).
- The Ownership of a file. `core` computes the Ownership from the diff hunks.
- The git Account of `alice`. `core` derives the Account from the author email ([`accounts.md`](../../../../docs/architecture/domains/accounts.md)).
- The Mention `#12` in the message. `core` finds the Mention in the stored message and derives a Link ([`links.md`](../../../../docs/architecture/domains/links.md), section "Mention").
- The status "Reachable Commit". `core` derives the status from the Facts of the Refs and the parent Commits.

## Read next

- [`../README.md`](../README.md): what `gix` does and does not do.
- [`how-indexing-works.md`](../../../../docs/architecture/how-indexing-works.md): the steps of one Indexing Run.
- [`recording.md`](../../../../docs/architecture/domains/recording.md): every rule and every table row for Facts.
