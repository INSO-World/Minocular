# Project

> Domain area `project` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), section "Subject": Project, Source, Source kind, Provider, Provider instance, Ref selection; section "Entities": Iid. Ports ([`ports.md`](../ports.md)): `ProjectCatalog`. The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `project` decides which Sources one Project binds and which Refs of those Sources count. Every entity and every Account belongs to exactly one Project.

## The Project an entity belongs to

Decision (Product Owner, 2026-11-20): every entity belongs to exactly one Project, and every Fact belongs to exactly one entity, so every Fact belongs to the Project of its entity. Example: Project P and Project Q each declare a VCS Source at `github.com/INSO-World/Binocular`. P holds one Commit `abc123` with the Facts that the VCS Source of P recorded, and Q holds a second Commit `abc123` with the Facts that the VCS Source of Q recorded. A Reset of P deletes the Commit `abc123` of P and leaves the Commit `abc123` of Q unchanged. The decision confirms non-goal N7 of [`vision.md`](../../project/vision.md).

Decision (Product Owner, 2026-11-20): an Account belongs to one Project too. The GitHub user `alice` in Project P and in Project Q is two Accounts, and a Reset of P deletes the Accounts of P. Analysis across Projects happens outside Binocular, by hand, until backlog item B17 of [`story-map.md`](../../project/story-map.md) gets a release.

## The key of a Source

Decision (2026-11-23, [`2026-11-23-concept-review.md`](../../review/2026-11-23-concept-review.md), decision 12a): the key of a Source is its Source id, which the Operator gives the Source in the Project configuration, such as `backend-git`. A change of the URL of the Source keeps the Source id, so every Fact of the Source keeps its Fact identity. `app` warns at start when the store holds a Source id that the configuration no longer names, and when the configuration names a URL that the store holds under another Source id. The Provider's own id of the repository, such as the id of a GitHub repository, is an attribute of the Source. Decision (Product Owner, 2026-12-02): `RunRegistry.beginIndexingRun` stores the Source ids and the URLs of the Project, and `RunStatusReader` returns them, so `app` compares the configuration with the last run at its start ([`indexing.md`](indexing.md), section "Where the rules are").

| # | Starting point | The Operator does | Result |
|---|---|---|---|
| 1 | Project P declares the VCS Source `backend-git` at `https://github.com/INSO-World/Binocular.git`, and the store holds the Facts and the Checkpoints of `backend-git`. | The Operator changes the URL of `backend-git` to `https://github.com/INSO-World/binocular-backend.git` and starts `index`. | The Indexing Run reads `backend-git` from its Checkpoints, and every stored Fact of `backend-git` keeps its Fact identity. |
| 2 | Project P declares the VCS Source `backend-git` at `https://github.com/INSO-World/Binocular.git`, and the store holds the Facts and the Checkpoints of `backend-git`. | The Operator renames the Source id `backend-git` to `backend` in the Project configuration and starts `index`. | `app` warns that the store holds the Source id `backend-git`, which the configuration no longer names, and that the URL of `backend` is stored under `backend-git`. The Indexing Run reads `backend` as a new Source. |

## The order of the Sources

Decision (Product Owner, 2026-12-07, issue #7): the Project configuration lists the Sources of a Project in an order, and `ProjectCatalog` returns the Sources of each Project in the order of the Project configuration. `Project` in `core` holds the Sources as a list in the order of the Project configuration, and rejects two Sources with one Source id. Two rules read the order of the Sources: when two Sources of one Project state two values for one attribute of one entity at one point in time, the value of the Source that the Project configuration lists first wins ([`recording.md`](recording.md), section "Current state", row 2 of the second table), and the order of the Sources is part of the configuration fingerprint ([`indexing.md`](indexing.md), section "Where the rules are"). The order of the Sources does not decide the order in which an Indexing Run starts the Sources ([`indexing.md`](indexing.md), section "Reading the Sources", rule 1). Example: the Project configuration of Project P lists the Sources `web-issues`, `backend-git`, `pipelines` and `app-issues`, in the order given. `ProjectCatalog` returns `web-issues`, `backend-git`, `pipelines` and `app-issues`, in the order given, and not `app-issues`, `backend-git`, `pipelines` and `web-issues`, the alphabetical order of the Source ids.

## The Ref selection

Decision (Product Owner, 2026-12-02): the Operator selects the Refs of a VCS Source with a list of glob patterns over the full ref name, such as `refs/heads/*`. A Ref counts for the Source when its full ref name, for example `refs/heads/main`, matches at least one pattern. v1.0 reads a mirror clone, so the branches of the remote lie under `refs/heads/` ([`roadmap.md`](../../project/roadmap.md), decision of 2026-12-02 on the clone). The selection is part of the configuration of the Source; `core` reads only the Refs that match.

## Invariants

The invariants of the domain area. The numbers are the numbers of the index in [`domain-model.md`](../domain-model.md), section "Invariants", which also defines the columns.

| # | Rule | Owner of the rule | Where Binocular enforces the rule | Test that proves the rule |
|---|---|---|---|---|
| 7 | Every entity belongs to exactly one Project, and the Source of each Fact belongs to the Project of the entity of the Fact. | Section "The Project an entity belongs to" | Type: a Fact carries its Source, and a Source carries its Project | `core` unit test: `core` rejects a batch with a Fact whose Source belongs to another Project than the batch. |
| 21 | Two Projects of one installation have two different Project prefixes, the first 48 bits of the iids of the two Projects. | [ADR 0008](../../adr/0008-entity-classes-and-the-iid.md), decision 4 | `app`, when `app` binds the configuration of the Projects | `app` unit test: `app` rejects the configuration of two Projects whose iids share the first 48 bits. |
