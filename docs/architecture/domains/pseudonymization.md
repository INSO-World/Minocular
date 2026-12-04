# Pseudonymization

> Domain area `pseudonymization` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), section "Pseudonymization": Identifying attribute, Pseudonymization, Pseudonymization layer, Pseudonymization switch, Pseudonym, Pseudonymization key. Ports ([`ports.md`](../ports.md)): none of its own; the Pseudonymization layer is a decorator of the read ports ([`ports.md`](../ports.md), section "Decisions this view fixes"). The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

Proposal ([ADR 0006](../../adr/0006-pseudonymization-layer.md)): the domain area `pseudonymization` describes how a Reader sees a Pseudonym in place of each Identifying attribute.

## Where the rules are

- The Pseudonymization layer, the Pseudonymization switch and the Pseudonymization key: [ADR 0006](../../adr/0006-pseudonymization-layer.md).
- The Identifying attributes of each kind of entity: [`domain-model.md`](../domain-model.md), section "Entities at a glance".

Undecided: whether the Pseudonymization layer replaces the iid of an Account in the output. Anyone who knows the Project id can compute the iid of a guessed key, such as the git Account `alice@example.org`, and compare the iid with an iid in the output ([ADR 0008](../../adr/0008-entity-classes-and-the-iid.md), section "Consequences"). The Product Owner settles the question before v2.0 starts, together with the status of [ADR 0006](../../adr/0006-pseudonymization-layer.md).

## Invariants

The invariants of the domain area. The numbers are the numbers of the index in [`domain-model.md`](../domain-model.md), section "Invariants", which also defines the columns.

| # | Rule | Owner of the rule | Where Binocular enforces the rule | Test that proves the rule |
|---|---|---|---|---|
| 16 | Every Provider attribute without an Attribute mapping counts as an Identifying attribute. | [ADR 0006](../../adr/0006-pseudonymization-layer.md), amendment "unmapped Provider attributes" | Pseudonymization layer of `core` | `core` unit test: with the Pseudonymization switch on, the Legacy export contains no unmapped Provider attribute in plain text. |
