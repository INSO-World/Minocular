# Compatibility

> Domain area `compatibility` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), section "Compatibility": Legacy mount, Legacy export, Parity test, GitLab archive. Ports ([`ports.md`](../ports.md)): the read ports, which the module `legacy` reads directly ([`modules.md`](../modules.md)). The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `compatibility` describes what the old backend served and what Binocular must keep serving: the Legacy mount, the Legacy export and the GitLab archive.

## Where the rules are

- The frozen interfaces, the real names until v2.2, the rule that the frozen schema never shapes the data model, and the items that the Legacy mount serves: constraints C3, C6, C12 and C17 of [`vision.md`](../../project/vision.md).
- The Legacy mount and the Legacy export as a module: [`driving/legacy/README.md`](../../../driving/legacy/README.md) and [`driving/legacy/CONTEXT.md`](../../../driving/legacy/CONTEXT.md).
- The recorded state of the old backend: [`old-backend.md`](../../research/old-backend.md), the single home for the `/graphQl` schema, the observed field values and the frozen test image. A research file: a dated record, not a rule.
