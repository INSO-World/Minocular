# CONTEXT — binocular-infrastructure-arangodb

No new domain terms. Storage-model vocabulary around the terms of the Glossary
([`../../CONTEXT.md`](../../CONTEXT.md)).

- **Document**: how an entity (a Project, an Issue) is stored. Mapping, not a domain term.
- **Edge**: how a Link is stored (ArangoDB's native graph). A Link stays a domain term in
  the glossary; here it is expressed as an edge.
- **Collection**: the container for one kind of document. Storage mechanics only.

This read-only store passes the read-port part of the store contract suite that the SQL
store passes.
