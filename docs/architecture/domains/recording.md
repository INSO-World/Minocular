# Recording

> Domain area `recording` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), section "Recording": Fact, Provider attribute, Canonical attribute, Attribute mapping, Reported fact, Observed fact, Current state, Truncated history, Baseline fact. Ports ([`ports.md`](../ports.md)): the read ports `CurrentStateReader`, `EntityFactReader` and `EntityListReader`. The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `recording` describes how one statement of a Source becomes a Fact, and how `core` computes the Current state from the Facts. The reasons for the rules below are in [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md).

## The shape of a Fact

Decision (Product Owner, 2026-11-20; [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "shape of a Fact"): a Fact states one value of one attribute of one entity, from one point in time. A Link is a Fact whose value is another entity.

Example, from the Jira changelog entry `10023` of 2026-11-03 09:12 UTC, in which `alice` moves `SHOP-123` from "To Do" to "In Progress" and changes the custom field Story Points from 3 to 5. The entry yields two Facts:

| Entity | Attribute | Value | From | Reported or observed | Source | Provider's own id | Indexing Run |
|---|---|---|---|---|---|---|---|
| Issue `SHOP-123` | status | `In Progress` | 2026-11-03T09:12Z | Reported | Jira ITS Source S | changelog entry `10023` | R7 |
| Issue `SHOP-123` | Story Points | `5` | 2026-11-03T09:12Z | Reported | Jira ITS Source S | changelog entry `10023` | R7 |

### Fact identity

Decision (Product Owner, 2026-11-20; [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "Fact identity"): two Facts are the same Fact when the two Facts agree on seven fields: the Source, the key of the entity, the attribute, the value, the point in time from which the value holds, Reported or observed, and the Provider's own id of the statement. The Indexing Run is lineage and is not part of the Fact identity. The store appends a Fact only when the store holds no Fact with the same Fact identity, so a second Indexing Run that reads the same statement appends nothing, and the stored Fact keeps the Indexing Run that first recorded the Fact. Changed on 2026-11-23 ([ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "concept review"): the Fact identity holds the SHA-256 digest of the value, which `core` computes, instead of the value.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds no Fact about `SHOP-123`. | Indexing Run R7 reads Jira changelog entry `10023`: `SHOP-123` status "In Progress" from 2026-11-03T09:12Z. | The store appends the Fact (Jira ITS Source S, `SHOP-123`, status, "In Progress", 2026-11-03T09:12Z, Reported, entry `10023`) with lineage R7. |
| 2 | The store holds the Fact of row 1 with lineage R7. | Indexing Run R8 reads Jira changelog entry `10023` again. | The store appends nothing; the stored Fact keeps lineage R7. |
| 3 | The store holds the Fact of row 1. | Indexing Run R8 reads Jira changelog entry `10040`: `SHOP-123` status "In Progress" from 2026-11-12T08:30Z, after a status "Done" from 2026-11-10T14:00Z. | The store appends a second Fact with the value "In Progress", because the point in time and the Provider's own id differ from the Fact of row 1. |
| 4 | The store holds no Fact about entry `10050` or `10051`. | Indexing Run R9 reads two Jira changelog entries, `10050` by a Jira automation and `10051` by the user `alice`, which both set `SHOP-123` to "Done" from 2026-11-25T09:00:00Z. | The store appends two Facts, because the Provider's own ids `10050` and `10051` differ; `core` can tell that both the automation and `alice` set the status. |
| 5 | The store holds no Fact about Ref `main` of the origin VCS Source V. | Indexing Run R7 observes on 2026-11-18T10:00Z that `main` points at `abc123`. | The store appends the Observed fact (V, Ref `main`, points at, `abc123`, 2026-11-18T10:00Z, Observed) with lineage R7. |
| 6 | The latest Fact about Ref `main` of V says `abc123`, as in row 5. | Indexing Run R8 observes on 2026-11-19T10:00Z that `main` still points at `abc123`. | `core` derives no Observed fact, because the value equals the latest known value; the store appends nothing. |
| 7 | The latest Fact about Ref `main` of V says `abc123`, as in row 5. | Indexing Run R9 observes on 2026-11-20T10:00Z, after a force-push, that `main` points at `def456`. | The store appends the Observed fact (V, Ref `main`, points at, `def456`, 2026-11-20T10:00Z, Observed) with lineage R9. |
| 8 | The store holds no Fact about Commit `abc123`. Project P has the origin VCS Source V and the fork VCS Source W, and both hold `abc123`, authored and committed by `alice@example.org` on 2026-11-02T07:00:00.000Z (08:00 in Vienna). | Indexing Run R7 reads `abc123` from V and from W. | The store appends two Facts about the one Commit `abc123` of P: (V, `abc123`, author email, `alice@example.org`, 2026-11-02T07:00:00.000Z, Reported, `abc123`) and the same fields with the Source W. The two Facts differ only in the Source, so the Fact identities differ. A projection counts Commits, not Facts, so `abc123` counts once in a contribution share. |

Proposal: the Provider's own id of the statement for a Fact without a statement of its own. A Fact that a Commit states, such as the author email of `abc123`, takes the hash of the Commit, because the Commit is the statement. An origin and a fork that both hold `abc123` yield two Facts, one per Source, as in row 8; the Source in the Fact identity keeps the two Facts apart, and `core` keeps the Commit as long as one Source holds the Commit (constraint C17 of [`vision.md`](../../project/vision.md)). An Observed fact, such as the position of Ref `main` in rows 5 to 7, has no Provider's own id; the point in time of the observation and the rule that `core` derives an Observed fact only when the value differs from the latest known value keep the Observed facts free of repeats.

### Reported fact or Observed fact

Decision (Product Owner, 2026-11-20): a Fact is a Reported fact only when the Provider states the point in time of the value, as an entry of the Jira changelog or a `renamed` event of a GitHub Issue does. A value that the Provider returns only as the current value of an item, without a point in time for the value, is an Observed fact from the point in time at which the Indexing Run read the value, and `core` derives the Observed fact only when the value differs from the latest known value of the attribute.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | GitHub Issue `#12` of ITS Source G was created on 2026-11-01; the store holds no Fact about the body of `#12`. | Indexing Run R7 reads on 2026-11-18T10:00Z the body "Login fails"; the GitHub REST API returns no edit history for the body. | The store appends the Observed fact (G, `#12`, body, "Login fails", 2026-11-18T10:00Z, Observed). The store holds no value of the body before 2026-11-18T10:00Z. |
| 2 | The latest Fact about the body of GitHub Issue `#12` of ITS Source G says "Login fails", as in row 1. | Indexing Run R8 reads on 2026-11-20T10:00Z the body "Login fails on Safari". | The store appends the Observed fact (G, `#12`, body, "Login fails on Safari", 2026-11-20T10:00Z, Observed). The edit happened at some point between 2026-11-18T10:00Z and 2026-11-20T10:00Z. |
| 3 | The store holds no Fact about the status of Jira Issue `SHOP-123` of Jira ITS Source S, created on 2026-11-01T08:00Z. | Indexing Run R7 reads changelog entry `10023`, which moves the status from "To Do" to "In Progress" from 2026-11-03T09:12Z. | The store appends two Reported facts: status "To Do" from 2026-11-01T08:00Z, the creation time of `SHOP-123`, and status "In Progress" from 2026-11-03T09:12Z. Both Facts carry the Provider's own id `10023`, because the "from" side of entry `10023` states the first value. |

Rejected: a Reported fact from the `updated_at` of the item, because the Provider moves `updated_at` when any field of the item or a comment changes, so `updated_at` gives a wrong point in time for one attribute.

### A cleared attribute and an item that the Source no longer holds

Decision (Product Owner, 2026-11-20; [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "absence"): absence is a value. A cleared attribute is a Fact whose value is the absent value, written ∅. An item that the Source no longer holds gets a Fact of the attribute `present` with the value `no`. No Fact refers to an earlier Fact, and no Fact retracts an earlier Fact.

1. The absent value ∅ is not the empty string. A user who sets the body of an Issue to `""` produces a Fact with the value `""`.
2. The earlier value is not stored again. The Fact that clears an attribute holds only ∅; the value before the change is the value of the Fact that precedes the clearing Fact.
3. Binocular reads no webhook. `core` finds an item that the Source no longer holds by comparison: at the end of a full Indexing Run, `core` compares the items that the store holds as present for the Source, inside the Index window, with the items that the full Indexing Run read, and appends `present, no` for every item that the full Indexing Run did not read ([ADR 0005](../../adr/0005-index-window-and-reset.md), "Run modes apply inside the window"). An incremental Indexing Run never appends `present, no`.
4. An item is present from its first Fact until a Fact `present, no`. `core` appends `present, yes` only when an Indexing Run reads an item whose latest `present` Fact says `no`.
5. An item that leaves the Index window gets no Fact `present, no` ([ADR 0005](../../adr/0005-index-window-and-reset.md)). A Commit never gets a Fact `present, no`; a Commit is a Commit of the Source while the Commit is a Reachable Commit ([`vcs.md`](vcs.md), section "Ref and Reachable Commit").
6. The Legacy mount and the Legacy export serve only the items whose latest `present` Fact is not `no` (constraint C17 of [`vision.md`](../../project/vision.md)).

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The latest Fact about the assignee of Jira Issue `SHOP-123` of Jira ITS Source S links `SHOP-123` to the Account `alice`. | Indexing Run R9 reads changelog entry `10060`, which changes the assignee of `SHOP-123` from `alice` to nothing from 2026-11-21T09:00Z. | The store appends the Reported fact (S, `SHOP-123`, assignee, ∅, 2026-11-21T09:00Z, Reported, `10060`). |
| 2 | The store holds GitHub Issue `#12` of ITS Source G, created on 2026-11-01 inside the Index window, with no Fact `present, no`. An admin deletes `#12` on GitHub. | The full Indexing Run R9 reads every Issue of G inside the Index window on 2026-11-22T10:00Z and does not read `#12`. | `core` appends the Observed fact (G, `#12`, present, `no`, 2026-11-22T10:00Z, Observed). The Legacy mount no longer serves `#12`; every earlier Fact of `#12` stays. |
| 3 | The store holds GitHub Issue `#12` of ITS Source G with no Fact `present, no`. An admin deletes `#12` on GitHub. | The incremental Indexing Run R9 reads the Issues of G that changed since the Checkpoint and does not read `#12`. | `core` appends nothing, because an incremental Indexing Run cannot tell a deleted item from an unchanged item. |
| 4 | The store holds the Jira worklog `30001` of `SHOP-123` of Jira ITS Source S with no Fact `present, no`. | Indexing Run R9 reads from `/worklog/deleted` that worklog `30001` was deleted at 2026-11-21T15:00Z. | The store appends the Reported fact (S, worklog `30001`, present, `no`, 2026-11-21T15:00Z, Reported), because Jira states the point in time of the deletion. |

Rejected: a retraction Fact that points at an earlier Fact, because a retraction needs an id for each Fact and Facts about Facts, and the Legacy mount would replay every retraction to find the items to serve.

### An attribute with several values

Decision (Product Owner, 2026-11-20): an attribute that holds several values at one point in time, such as the labels or the assignees of an Issue, yields one Fact per member. A member is an entity or a text, and the attribute names the member in brackets. A member entity is the target of a Link from the item that holds the attribute, and the attribute names the Link type and the member entity, as in `labelled[Label bug]`. A Fact with a member text is not a Link, as in `conflicting file[src/Main.kt]` ([`its.md`](its.md), section "Merge conflict state of a Change Request"). Changed on 2026-11-27: a member may be a text, because a GitLab Change Request names a conflicting file only by its path, and the key of a File also needs a VCS Source. For a member entity and for a member text, the value `yes` adds the member, and the absent value ∅ removes the member (section "A cleared attribute and an item that the Source no longer holds"). A label is a Label entity ([`its.md`](its.md), section "Label"); an assignee is an Account, one Link per assignee. When a Provider states the whole set, as a Jira changelog entry does, the Attribute mapping compares the "from" set with the "to" set of the entry and yields one Fact per added member and one Fact per removed member.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds no Fact about the labels of GitHub Issue `#12` of ITS Source G. | Indexing Run R7 reads GitHub event `501`, `labeled` "bug", from 2026-11-02T10:00Z. | The store appends (G, `#12`, `labelled[Label bug]`, `yes`, 2026-11-02T10:00Z, Reported, `501`). |
| 2 | The store holds the Fact of row 1: GitHub Issue `#12` of ITS Source G has the label "bug". | Indexing Run R7 reads GitHub event `502`, `labeled` "ui", from 2026-11-03T10:00Z. | The store appends (G, `#12`, `labelled[Label ui]`, `yes`, 2026-11-03T10:00Z, Reported, `502`); `#12` has the labels "bug" and "ui". |
| 3 | GitHub Issue `#12` of ITS Source G has the labels "bug" and "ui", as in row 2. | Indexing Run R7 reads GitHub event `503`, `unlabeled` "bug", from 2026-11-05T10:00Z. | The store appends (G, `#12`, `labelled[Label bug]`, ∅, 2026-11-05T10:00Z, Reported, `503`); `#12` has the label "ui". |
| 4 | Jira Issue `SHOP-123` of Jira ITS Source S has the labels "bug" and "ui". | Indexing Run R9 reads changelog entry `10070`, which changes the labels of `SHOP-123` from "bug ui" to "ui" from 2026-11-21T11:00Z. | The store appends one Fact, (S, `SHOP-123`, `labelled[Label bug]`, ∅, 2026-11-21T11:00Z, Reported, `10070`). The label "ui" is in both sets, so the Attribute mapping yields no Fact for "ui". |

Rejected: one Fact that holds the whole set, such as `labels {bug, ui}`. A GitHub event names only one label, so `core` would compute the set from the Facts the store already holds, and one event that an Indexing Run misses would make every later set wrong.

### Who made a change

Decision (Product Owner, 2026-11-20): a Fact has no field for the person who made the change. The statement that carries the change is an entity of its own, and the Provider's own id of the statement in the Fact identity joins each Fact to the statement. For an ITS Source and a CI Source, the statement is a Provider event, such as a Jira changelog entry, a GitHub issue event or a GitLab resource event, keyed by its Source and the Provider's own id, with the Link "authored by" to the Account of the person. For a VCS Source, the statement is the Commit, which has the Link "authored by" to a git Account ([`accounts.md`](accounts.md), section "Accounts and the attributes that point at a person"). An Observed fact has no statement, so `core` knows no person for an Observed fact.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds no Fact from Jira changelog entry `10023` of Jira ITS Source S. | Indexing Run R7 reads entry `10023`, written by `alice` at 2026-11-03T09:12Z, which moves `SHOP-123` to "In Progress" and sets Story Points to 5. | The store appends the Provider event (S, `10023`) with the Link "authored by" to the Account `alice` and two Facts about `SHOP-123`, status "In Progress" and Story Points 5, each with the Provider's own id `10023`. No Fact about `SHOP-123` names `alice`. |
| 2 | The store holds the Provider events (S, `10050`) "authored by" the Account of the Jira automation and (S, `10051`) "authored by" the Account `alice`, and one Fact status "Done" of `SHOP-123` from 2026-11-25T09:00:00Z for each of the two Provider events. | A technical lead asks which Accounts changed `SHOP-123` on 2026-11-25 (use case TL4 of [`use-cases.md`](../use-cases.md)). | `core` joins the two Facts to the Provider events `10050` and `10051` and answers: the Account of the Jira automation and the Account `alice`. |
| 3 | The store holds the Observed fact (GitHub ITS Source G, `#12`, body, "Login fails on Safari", 2026-11-20T10:00Z, Observed). | A technical lead asks who changed the body of `#12`. | `core` answers that the Source states no person, because an Observed fact has no Provider event. |

Rejected: a field for the person on every Fact, because the field would repeat the person on each Fact of one statement, stay empty on every Observed fact, and put an Identifying attribute ([ADR 0006](../../adr/0006-pseudonymization-layer.md)) on every Fact instead of on one Link per statement.

### The fields of a Fact

Decision (Product Owner, 2026-11-21): a Fact has exactly eight fields. Fields 1 to 7 are the Fact identity (section "Fact identity"); field 8 is the lineage.

| # | Field | Example |
|---|---|---|
| 1 | The Source that recorded the Fact | Jira ITS Source S |
| 2 | The entity, as its kind and its key inside the Project ([`domain-model.md`](../domain-model.md), section "The key of an entity inside its Project") | Issue `SHOP-123` |
| 3 | The attribute | `status`; `labelled[Label bug]` |
| 4 | The value; the Fact identity holds the SHA-256 digest of the value over the canonical encoding of section "Encoding a value for its digest", which `core` computes ([ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "concept review") | `In Progress` |
| 5 | The point in time from which the value holds | `2026-11-03T09:12Z` |
| 6 | Reported or observed (section "Reported fact or Observed fact") | Reported |
| 7 | The Provider's own id of the statement: the id of a Provider event, the hash of a Commit, or none for an Observed fact | `10023` |
| 8 | The Indexing Run that first recorded the Fact | R7 |

Changed on 2026-11-27: field 6 of an Observed fact also states whether the Observed fact is a Baseline fact ([`indexing.md`](indexing.md), section "Invariants"). The Fact identity holds only whether a Fact is a Reported fact or an Observed fact, and does not hold whether an Observed fact is a Baseline fact.

The value has one of six types: text, number, point in time, `yes` or `no`, a reference to an entity, and the absent value ∅. A Fact whose value is a reference to an entity is a Link. Example: Jira returns the Story Points of `SHOP-123` as `5.0`, and the Fact holds the number 5.

### Encoding a value for its digest

Decision (Product Owner, 2026-12-02): the digest of the value in field 4 is SHA-256 over one type byte followed by the bytes for the value in the table below. `core` freezes the table for v1.0, because the digest is part of the Fact identity ([ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "concept review"). Decision (Product Owner, 2026-12-09, issue #6): the column "Type byte", the length before the name of the `EntityKind` in the row "Reference", and four rules of the rows "Number" and "Point in time": `core` writes the UTF-8 bytes of the decimal text, a number has no exponent, a number between -1 and 1 carries a `0` before the decimal point, and a point in time before 1970-01-01T00:00:00Z carries a leading `-`.

| Type | Type byte | Bytes after the type byte |
|---|---|---|
| Text | `01` | The UTF-8 bytes of the text, not normalised: the text `é` as one code point and the text `e` followed by the combining acute accent U+0301 yield two digests |
| Number | `02` | The UTF-8 bytes of the plain decimal text, without an exponent, without a trailing zero after the decimal point and without a trailing decimal point, such as `5` for the value Jira states as `5.0`, `50` for the value Jira states as `50.0` and `100` for the number 100; a number between -1 and 1 carries a `0` before the decimal point, such as `0.5` for one half; a negative number carries a leading `-`, such as `-4` |
| Point in time | `03` | The UTF-8 bytes of the milliseconds since 1970-01-01T00:00:00Z, as decimal text, such as `1793602800000` for 2026-11-02T07:00:00.000Z; a point in time before 1970-01-01T00:00:00Z carries a leading `-`, such as `-1` for 1969-12-31T23:59:59.999Z |
| `yes` or `no` | `04` | One byte: `01` for `yes`, `00` for `no` |
| Reference | `05` | The name of the constant of the enum `EntityKind` in `core`, such as `COMMIT` or `FILE_CHANGE`, then each part of the key of the entity (`EntityKey.canonicalParts`, [ADR 0008](../../adr/0008-entity-classes-and-the-iid.md), decision 4). The name and each part use the length-prefixed UTF-8 encoding that [ADR 0008](../../adr/0008-entity-classes-and-the-iid.md) decision 4 defines for the iid. Example: a Reference to the Commit `abc123` yields the bytes `00 00 00 06`, the UTF-8 bytes of `COMMIT`, `00 00 00 06` and the UTF-8 bytes of `abc123` |
| ∅ (the absent value) | `06` | No bytes |

`core` writes no length before the bytes of a text, of a number or of a point in time, because the bytes of the value end the encoding. The digest of a Reference holds the name of the `EntityKind`, so a rename of an `EntityKind` changes the digest of every Reference to an entity of the `EntityKind`, as the rename changes the iid of every entity of the `EntityKind`. The unit test `EntityKindTest` of `core` holds the name of every `EntityKind`, so a rename or a removal of an `EntityKind` fails the build.

Decision (Product Owner, 2026-12-09, issue #6): `core` rejects a text that holds a lone half of a UTF-16 character pair with an exception. Java stores each character above U+FFFF as a UTF-16 character pair of two halves, such as the emoji U+1F600 as U+D83D followed by U+DE00. A text that holds only one of the two halves, such as U+D83D alone, has no UTF-8 bytes. Without the rejection, Java writes the byte `3F` (`?`) for the lone half, so the text U+D83D and the text `?` would yield one digest. An indexer replaces each lone half before the indexer creates the text, such as with the replacement character U+FFFD. [ADR 0008](../../adr/0008-entity-classes-and-the-iid.md), decision 4, owns the rule for a lone half of a UTF-16 character pair in a part of the key of an entity.

Three examples of the rule: the numbers 5 and 5.0 yield one digest, the empty text and ∅ yield two digests, and the text `5` and the number 5 yield two digests.

Rejected: ASCII letters as type bytes, such as `T` for a text, because nobody reads the encoded bytes: the store keeps the digest and the value, and never the encoded bytes. Rejected: the name of the `EntityKind` of a Reference without its length, because the digest of a Reference would then use an encoding that the iid does not use.

A Fact has no field for the following five things, because another field or another entity already holds each:

| Not a field | Where the information is |
|---|---|
| The Project | The Source of field 1 belongs to exactly one Project. |
| The point in time until which the value holds | The next Fact about the same attribute of the same entity from the same Source ends the value. |
| The point in time at which the store appended the Fact | The Indexing Run of field 8 holds its start time and its end time. |
| The person who made the change | The Provider event or the Commit of field 7 holds the Link "authored by" (section "Who made a change"). |
| The Attribute mapping that interprets the attribute | `core` applies the Attribute mappings when `core` reads the Facts (section "Attributes: open capture, closed interpretation"). |

## Current state

Decision (2026-11-23, [`2026-11-23-concept-review.md`](../../review/2026-11-23-concept-review.md), decision 2a): the value of one attribute of one entity from one Source at a point in time T is the value of the latest Fact about the attribute whose point in time (field 5 of section "The fields of a Fact") lies at or before T. `core` orders the Facts by the point in time and never by the order in which the store appended the Facts, so a Rebuild of the touched entities yields projections equal to the projections of a Rebuild of every entity (invariant 13). `core` orders a Baseline fact by its own point in time, as every Fact ([ADR 0005](../../adr/0005-index-window-and-reset.md), decision 2b of the review). Before the point in time of the first Fact about the attribute, the value of the attribute is unknown.

| # | Starting point | Facts in the store | Result |
|---|---|---|---|
| 1 | Project P has the GitHub ITS Source G and the Index window from 2024-01-01 to 2024-12-31. GitHub Issue `#12` of G was closed in 2023, reopened on 2024-06-01T09:00Z and closed again on 2025-02-01T09:00Z. | Indexing Run R7 on 2026-11-20T10:00Z appended the Baseline fact (G, `#12`, `state`, `closed`, 2026-11-20T10:00Z, Observed) and the Reported fact (G, `#12`, `state`, `open`, 2024-06-01T09:00Z, Reported, the id of the `reopened` event). The store holds no Fact from 2025-02-01, because 2025-02-01 lies outside the Index window. | The `state` of `#12` is unknown before 2024-06-01T09:00Z, `open` from 2024-06-01T09:00Z, and `closed` from 2026-11-20T10:00Z. The Current state of `#12` is `closed`. |
| 2 | The store holds the Fact (Jira ITS Source S, `SHOP-123`, status, "Done", 2026-11-12T08:30Z, Reported, entry `10040`), appended by Indexing Run R8. | Indexing Run R9 appends the Fact (S, `SHOP-123`, status, "In Progress", 2026-11-05T10:00Z, Reported, entry `10035`), which R8 did not read. | The status of `SHOP-123` is "In Progress" from 2026-11-05T10:00Z and "Done" from 2026-11-12T08:30Z. The Current state of `SHOP-123` stays "Done", although the store appended entry `10035` after entry `10040`. |

Decision (Product Owner, 2026-12-02): the two rows below fix which value wins when two Facts compete. Each Rebuild then computes an identical Current state, and the Operator controls the order of the Sources; that order is part of the configuration fingerprint, so reordering the Sources starts a Rebuild of every entity ([`indexing.md`](indexing.md), section "Where the rules are").

| # | Case | The value that wins |
|---|---|---|
| 1 | Two Facts about one attribute hold one point in time, such as the Jira changelog entries `10050` and `10051` of section "Fact identity", row 4 | The Fact with the greater id of the statement at the Provider wins. `core` orders the ids as one total order: an id that holds only digits outranks an id that holds any other character; two ids that hold only digits compare as numbers; two other ids compare as text. The order has no cycle: no id is both all digits and not all digits (decision of 2026-12-03, review of pull request 33; the first wording mixed the numeric and the text comparison and allowed a cycle). When the two ids are equal, a Reported fact wins over an Observed fact. When the two Facts are both Reported or both Observed and the two ids are equal, which includes the two empty ids of two Observed facts, the Fact with the smaller value digest (section "Encoding a value for its digest") wins (decision of 2026-12-02, review of pull request 33). |
| 2 | Two Sources of one Project state two values for one attribute of one entity at one point in time, so the class of the entity holds one of the two ([ADR 0008](../../adr/0008-entity-classes-and-the-iid.md), decision 5) | The value of the Source that the Project configuration lists first wins ([`project.md`](../../architecture/domains/project.md)). A Fact with a later point in time wins over a Fact with an earlier point in time regardless of the Source order: rule 2 breaks a tie of one point in time only (decision of 2026-12-02, review of pull request 33). |

## Attributes: open capture, closed interpretation

Decision (Product Owner, 2026-11-20): Binocular stores every Provider attribute of every item that an Indexing Run reads, and interprets only Canonical attributes.

1. An Indexing Run stores every Provider attribute of each item that the Indexing Run reads from a Provider, under the name that the Provider gives the Provider attribute, such as `jira:customfield_10016`. A later use case therefore finds the Provider attribute already stored.
2. The domain model names the Canonical attributes of each kind of entity. An Attribute mapping turns a Provider attribute into a Canonical attribute. Binocular ships the Attribute mappings that hold for every instance of a Provider, such as the Jira field `status` to the status of an Issue. The Operator adds the Attribute mappings of one Source, such as `customfield_10016` of the Jira Source S to the Story Points of an Issue.
3. Projections, derived values and the filters of a query read only Canonical attributes. A Provider attribute without an Attribute mapping stays stored and uninterpreted. Changed on 2026-11-26 ([ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "reading"): the read port of the Facts of an entity returns every Fact of the entity, also a Fact of a Provider attribute.
4. Every Provider attribute without an Attribute mapping counts as an Identifying attribute ([ADR 0006](../../adr/0006-pseudonymization-layer.md), amendment "unmapped Provider attributes"). Example: a Jira custom field "Reviewer" that holds a Jira user never appears on a mount or in an export while the Pseudonymization switch of the mount or the export is on.

Cost: the store holds every Provider attribute, for example about 100 fields per Jira issue, of which jira.xwiki.org defines 32 as custom fields ([`public-jira-instances.md`](../../research/public-jira-instances.md), section 3b). Storing them costs no additional request to the Provider, because the Indexing Run reads the whole item anyway.

Undecided: the Canonical attributes of each kind of entity; the questions on the entities settle the Canonical attributes.

## Invariants

The invariants of the domain area. The numbers are the numbers of the index in [`domain-model.md`](../domain-model.md), section "Invariants", which also defines the columns.

| # | Rule | Owner of the rule | Where Binocular enforces the rule | Test that proves the rule |
|---|---|---|---|---|
| 1 | The store appends no Fact whose Fact identity the store already holds. | Section "Fact identity" | Store contract of `FactLog` | `core-testkit`: appending one batch twice leaves the store with the Facts of one append. |
| 2 | The store appends a batch with its Facts, its Commit stubs, its Blobs and its Checkpoint completely or not at all, and writes a chunk of a Rebuild completely or not at all. | [`domain-model.md`](../domain-model.md), section "Consistency boundaries" | Store contract of `FactLog` | `core-testkit`: a store that fails in the middle of a batch holds none of the Facts, the Commit stubs, the Blobs or the Checkpoint of the batch; a store that fails in the middle of a chunk holds none of the projections of the chunk. |
| 3 | No Indexing Run changes or removes a stored Fact; only a Reset removes Facts, and only the Facts of its Project. | [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), decision "Facts are append-only"; [ADR 0005](../../adr/0005-index-window-and-reset.md) | Type: the port `FactLog` has no operation that changes or removes a Fact; store contract of `RunRegistry` for the Reset | `core-testkit`: a Reset of Project P leaves every Fact of Project Q unchanged. |
| 8 | A Reported fact carries the Provider's own id of its statement; an Observed fact carries none. | Sections "Fact identity" and "The fields of a Fact" | Type | `core` unit test: constructing a Reported fact without the Provider's own id fails to compile or fails at construction. |
| 9 | `core` derives an Observed fact only when the value differs from the latest known value of the same attribute of the same entity from the same Source. | Sections "Fact identity" and "Reported fact or Observed fact" | `core` rule | `core` unit test: two Indexing Runs that read the same current value append one Observed fact. |
| 10 | The absent value ∅ is not the empty string. | Section "A cleared attribute and an item that the Source no longer holds" | Type: ∅ is a value type of its own | `core` unit test: a Fact with the value `""` and a Fact with ∅ have different Fact identities. |
| 11 | Only a full Indexing Run appends a Fact `present, no`, never for an item outside the Index window, and never for a Commit. | Section "A cleared attribute and an item that the Source no longer holds" | `core` rule | Contract suite of `ItsSource` and `CiSource`; `core` unit test for the Commit. |
| 12 | The diff hunks, the Ownership, a Mention, a Reachable Commit, a git Account and a derived Link are never Facts. | [`vcs.md`](vcs.md), sections "Commit, File, File change and Blob" and "Ref and Reachable Commit"; [`links.md`](links.md), section "Mention"; [`accounts.md`](accounts.md), section "Accounts and the attributes that point at a person" | Type: no attribute of a Fact holds such a value; `core` computes each in a projection | `core` unit test: a rebuild after a change of the diff algorithm, the Author matching strategy or the ITS Sources of a Project appends no Fact. |
| 13 | A Rebuild of the entities that the Indexing Runs after the Rebuild marker touched yields projections equal to the projections of a Rebuild of every entity of the Project. | [`domain-model.md`](../domain-model.md), section "Consistency boundaries"; [`indexing.md`](indexing.md), section "Rebuild" | `core` rule | `core-testkit`: for a fixed set of Facts that two Indexing Runs append, the projections after the Rebuild of each Indexing Run equal the projections after one Rebuild of every entity, for every store. |
| 15 | Projections, derived values and the filters of a query read only Canonical attributes; the read port of the Facts of an entity returns every Fact of the entity, also a Fact of a Provider attribute. | Section "Attributes: open capture, closed interpretation"; [ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "reading" | Type: the Current state and the filter of a list take Canonical attributes only | `core` unit test: a Provider attribute without an Attribute mapping appears in no Current state and in no derived value, and appears in the Facts of its entity. |
| 19 | `core` orders the Facts of one attribute of one entity from one Source by their point in time, never by the order in which the store appended the Facts. | Section "Current state" | `core` rule | `core` unit test: appending the two Facts of row 2 of section "Current state" in either order yields the Current state "Done" of `SHOP-123`. |
