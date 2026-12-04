# Facts by example: GitLab

This page follows one Issue from the answers of GitLab to the Facts in the store. The page adds no rule. [`recording.md`](../../../docs/architecture/domains/recording.md) owns the rules, and [`CONTEXT.md`](../../../CONTEXT.md) owns the words.

A Fact states one value of one attribute of one entity from one point in time. A stored Fact never changes. A new value becomes a new Fact, and the earlier Fact stays.

## The example

The Project P has the GitLab ITS Source S on the host `gitlab.example.org`. On 2026-11-15T08:00Z the user `alice` opens the Issue `#12` with the description "Login fails". On 2026-11-19T08:00Z the user `bob` adds the label "bug". The Indexing Run R8 reads S on 2026-11-21T10:00Z. [`its.md`](../../../docs/architecture/domains/its.md), section "Note and System Note", row 2, also uses the Issue `#12`.

The ids of events and Notes in the examples have three or four digits, so that you can read them. Real ids can have more digits.

## What GitLab returns

GitLab returns the Issue with its current values. GitLab returns each label change as an event, and writes a System Note for each label change. The JSON below shows only the fields that this page uses. Each real answer has more fields.

The answer for the Issue, from `GET /projects/:id/issues/12`:

```json
{ "iid": 12, "state": "opened", "created_at": "2026-11-15T08:00:00.000Z",
  "description": "Login fails", "author": { "id": 42, "username": "alice" } }
```

One element of the answer for the label events of the Issue, from `GET /projects/:id/issues/12/resource_label_events`:

```json
{ "id": 601, "created_at": "2026-11-19T08:00:00.000Z", "action": "add",
  "user": { "id": 57, "username": "bob" }, "label": { "id": 73, "name": "bug" } }
```

One element of the answer for the notes of the Issue, from `GET /projects/:id/issues/12/notes`:

```json
{ "id": 9101, "body": "added ~bug label", "created_at": "2026-11-19T08:00:00.000Z",
  "system": true, "author": { "id": 57, "username": "bob" } }
```

The endpoints are the endpoints of GitLab. The page does not fix which endpoint `indexer/gitlab` calls. The field names match the API documentation of GitLab on 2026-11-25.

## The Facts of the run R8

The run R8 stores the Facts below. Each row shows the eight fields of a Fact ([`recording.md`](../../../docs/architecture/domains/recording.md), section "The fields of a Fact").

| Source | Entity | Attribute | Value | From | Reported or observed | Provider's own id | Run |
|---|---|---|---|---|---|---|---|
| S | Issue `#12` | `state` | `opened` | 2026-11-15T08:00Z | Reported | `#12` | R8 |
| S | Issue `#12` | `labelled[Label bug]` | `yes` | 2026-11-19T08:00Z | Reported | `601` | R8 |
| S | Issue `#12` | body | `Login fails` | 2026-11-21T10:00Z | Observed | none | R8 |

The store also appends the Provider event (S, `601`) with the Link "authored by" to the Account (`gitlab.example.org`, user id `57`). The store appends the Note (S, `9101`) with its text and `system` set to `yes`. The Note yields no Fact about the labels of `#12`.

## Where each field comes from

| Field | In the example | Comes from |
|---|---|---|
| Source | S | The configuration of the Project. The Source id of S. |
| Entity | Issue `#12` | The field `iid` of the Issue. The Source and the `iid` form the key. |
| Attribute | `labelled[Label bug]` | The Attribute mapping. The label event with the label "bug" names this attribute. The GitLab field `description` becomes the attribute `body`. |
| Value | `yes` | The field `action` of the label event. `add` gives `yes`. `remove` gives the absent value ∅. |
| From | 2026-11-19T08:00Z | The field `created_at` of the label event. GitLab states the time, so the Fact is a Reported fact. |
| Reported or observed | Observed, for the body | GitLab returns the current description without a time. The field `updated_at` changes with every edit of the Issue. Binocular does not use the field, so the Fact takes the time of the read ([`recording.md`](../../../docs/architecture/domains/recording.md), section "Reported fact or Observed fact"). |
| Provider's own id | `601` | The field `id` of the label event. The Fact `state` takes `#12`, because the creation of the Issue is the statement. |
| Run | R8 | The Indexing Run that first records the Fact. |

## The next run

On 2026-11-23T09:00Z `bob` removes the label "bug". GitLab adds the label event `602` and the System Note `9103`, "removed ~bug label". The Indexing Run R9 reads S on 2026-11-24T10:00Z.

| # | Statement that R9 reads | What the store does |
|---|---|---|
| 1 | Label event `601`: `add` "bug" from 2026-11-19T08:00Z, read again. | The store appends nothing, because the store holds the Fact identity of label event `601` ([`recording.md`](../../../docs/architecture/domains/recording.md), section "Fact identity", row 2). |
| 2 | Label event `602`: `remove` "bug" from 2026-11-23T09:00Z. | The store appends (S, `#12`, `labelled[Label bug]`, ∅, 2026-11-23T09:00Z, Reported, `602`). The Fact of event `601` stays. |
| 3 | The System Note `9103` with the text "removed ~bug label". | The store appends the Note (S, `9103`) with its text. The Note yields no Fact about `#12`, because the Fact comes from event `602` ([`its.md`](../../../docs/architecture/domains/its.md), section "Note and System Note"). |
| 4 | The Issue `#12` with the description "Login fails". | The store appends nothing, because the value equals the latest known value of the body ([`recording.md`](../../../docs/architecture/domains/recording.md), invariant 9). |

The removal of the label did not delete a Fact. The removal added a Fact with the absent value ∅. After R9, `core` derives the Current state: `#12` has no label. The Facts of `labelled[Label bug]` in time order give the history: `yes` from 2026-11-19T08:00Z and ∅ from 2026-11-23T09:00Z.

## What does not become a Fact

- The text of a System Note. The store holds the text, and `core` derives no Fact from the text ([`its.md`](../../../docs/architecture/domains/its.md), section "Note and System Note").
- The Status category "to do" of an Issue with the state `opened`. `core` derives the Status category with an Attribute mapping. The Fact keeps the GitLab value `opened` ([`its.md`](../../../docs/architecture/domains/its.md), section "Issue and Status category").
- A Mention such as `#12` or `!214` in a text. `core` finds the Mention through the port `MentionFinder` and derives a Link ([`links.md`](../../../docs/architecture/domains/links.md), section "Mention").
- The GitLab project. The Project of Binocular binds the Sources, so the GitLab project becomes no entity ([`CONTEXT.md`](../CONTEXT.md)).

## Read next

- [`../README.md`](../README.md): what `indexer/gitlab` does and does not do.
- [`its.md`](../../../docs/architecture/domains/its.md): the rules for Issues, Change Requests, Notes and Labels.
- [`ci.md`](../../../docs/architecture/domains/ci.md): the rows for Pipeline Runs and Pipeline Jobs, with the retry rows of GitLab.
- [`recording.md`](../../../docs/architecture/domains/recording.md): every rule and every table row for Facts.
