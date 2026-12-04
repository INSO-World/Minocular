# CONTEXT — binocular-core-testkit

No provider vocabulary and no new domain terms — it reuses the port terms of the shared
glossary ([`../CONTEXT.md`](../CONTEXT.md)).

A "contract test" here is an abstract suite that proves one port's behaviour; the concrete
implementation is whatever store or indexer it is run against. Contrast with the unit
tests, which live in the module they test. The suites are named after the ports in
[`docs/architecture/ports.md`](../docs/architecture/ports.md).
