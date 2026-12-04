# Facts by example: GitHub

This page follows one Issue from the answers of GitHub to the Facts in the store. The page adds no rule. [`recording.md`](../../../docs/architecture/domains/recording.md) owns the rules, and [`CONTEXT.md`](../../../CONTEXT.md) owns the words.

A Fact states one value of one attribute of one entity from one point in time. A stored Fact never changes. A new value becomes a new Fact, and the earlier Fact stays.

## The example

The Project P has the GitHub ITS Source G. On 2026-11-01T09:00Z the user `alice` opens the Issue `#12` with the body "Login fails". On 2026-11-02T10:00Z the user `bob` adds the label "bug". The Indexing Run R1 reads G on 2026-11-02T12:00Z. [`domain-model.md`](../../../docs/architecture/domain-model.md), section "Worked example", scene 1, also uses the Issue `#12`.

The event ids in the examples have three digits, so that you can read them. Real ids of GitHub events can have 11 digits.

## What GitHub returns

GitHub returns the Issue with its current values. GitHub returns each change of the Issue as an event. The JSON below shows only the fields that this page uses. Each real answer has more fields.

The answer for the Issue, from `GET /repos/{owner}/{repo}/issues/12`:

```json
{ "number": 12, "state": "open", "created_at": "2026-11-01T09:00:00Z",
  "body": "Login fails", "user": { "login": "alice", "id": 583231 } }
```

One element of the answer for the events of the Issue, from `GET /repos/{owner}/{repo}/issues/12/events`:

```json
{ "id": 501, "event": "labeled", "created_at": "2026-11-02T10:00:00Z",
  "actor": { "login": "bob", "id": 761204 }, "label": { "name": "bug", "color": "d73a4a" } }
```

The endpoints are the endpoints of GitHub. The page does not fix which endpoint `indexer/github` calls. The field names match the live answers of the GitHub REST API on 2026-11-25.

## The Facts of the run R1

The run R1 stores the Facts below. Each row shows the eight fields of a Fact ([`recording.md`](../../../docs/architecture/domains/recording.md), section "The fields of a Fact").

| Source | Entity | Attribute | Value | From | Reported or observed | Provider's own id | Run |
|---|---|---|---|---|---|---|---|
| G | Issue `#12` | `state` | `open` | 2026-11-01T09:00Z | Reported | `#12` | R1 |
| G | Issue `#12` | `labelled[Label bug]` | `yes` | 2026-11-02T10:00Z | Reported | `501` | R1 |
| G | Issue `#12` | body | `Login fails` | 2026-11-02T12:00Z | Observed | none | R1 |

The store also appends the Provider event (G, `501`) with the Link "authored by" to the Account `bob`. The Issue `#12` has the Link "authored by" to the Account `alice`. No Fact of `#12` holds the name of a person ([`recording.md`](../../../docs/architecture/domains/recording.md), section "Who made a change").

## Where each field comes from

| Field | In the example | Comes from |
|---|---|---|
| Source | G | The configuration of the Project. The Source id of G. |
| Entity | Issue `#12` | The field `number` of the Issue. The Source and the number form the key. |
| Attribute | `labelled[Label bug]` | The Attribute mapping. The event `labeled` with the label "bug" names this attribute. |
| Value | `yes` | The kind of the event. `labeled` gives `yes`. `unlabeled` gives the absent value ∅. |
| From | 2026-11-02T10:00Z | The field `created_at` of the event. GitHub states the time, so the Fact is a Reported fact. |
| Reported or observed | Observed, for the body | GitHub returns the current body without a time. The Fact is an Observed fact from the time of the read. |
| Provider's own id | `501` | The field `id` of the event. The Fact `state` takes `#12`, because the creation of the Issue is the statement. |
| Run | R1 | The Indexing Run that first records the Fact. |

## The next run

On 2026-11-03T10:00Z `bob` adds the label "ui". On 2026-11-05T10:00Z `bob` removes the label "bug". The Indexing Run R2 reads G on 2026-11-06T08:00Z.

| # | Statement that R2 reads | What the store does |
|---|---|---|
| 1 | Event `501`: `labeled` "bug" from 2026-11-02T10:00Z, read again. | The store appends nothing, because the store holds the Fact identity of event `501` ([`recording.md`](../../../docs/architecture/domains/recording.md), section "Fact identity", row 2). |
| 2 | Event `502`: `labeled` "ui" from 2026-11-03T10:00Z. | The store appends (G, `#12`, `labelled[Label ui]`, `yes`, 2026-11-03T10:00Z, Reported, `502`). |
| 3 | Event `503`: `unlabeled` "bug" from 2026-11-05T10:00Z. | The store appends (G, `#12`, `labelled[Label bug]`, ∅, 2026-11-05T10:00Z, Reported, `503`). The Fact of event `501` stays. |
| 4 | The Issue `#12` with the body "Login fails". | The store appends nothing, because the value equals the latest known value of the body ([`recording.md`](../../../docs/architecture/domains/recording.md), invariant 9). |

The removal of the label did not delete a Fact. The removal added a Fact with the absent value ∅. After R2, `core` derives the Current state: `#12` has the label "ui". The Facts of `labelled[Label bug]` in time order give the history: `yes` from 2026-11-02T10:00Z and ∅ from 2026-11-05T10:00Z.

## What does not become a Fact

- The Status category "done" of a closed Issue. `core` derives the Status category with an Attribute mapping. The Fact keeps the GitHub value `closed` ([`its.md`](../../../docs/architecture/domains/its.md), section "Issue and Status category").
- A Mention such as `#12` in a text. `core` finds the Mention in the stored text through the port `MentionFinder` and derives a Link ([`links.md`](../../../docs/architecture/domains/links.md), section "Mention").
- The name and the avatar of `alice`. Only the Account holds them ([`accounts.md`](../../../docs/architecture/domains/accounts.md)).
- A GitHub Project board. A board maps to nothing ([`CONTEXT.md`](../CONTEXT.md)).

## Read next

- [`../README.md`](../README.md): what `indexer/github` does and does not do.
- [`its.md`](../../../docs/architecture/domains/its.md): the rules for Issues, Change Requests, Notes and Labels.
- [`ci.md`](../../../docs/architecture/domains/ci.md): the rows for Pipeline Runs and Pipeline Jobs.
- [`recording.md`](../../../docs/architecture/domains/recording.md): every rule and every table row for Facts.
