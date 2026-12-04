---
status: proposed
---

# OAuth 2.1 and JWTs for the query surface; Readers are configuration

Status `proposed` since 2026-11-23 ([`2026-11-23-concept-review.md`](../review/2026-11-23-concept-review.md), decisions 5b and 13a): the probe of static MCP client registration below and the query depth and cost limits of the query surface are settled before v2.0 starts. v1.0 is a local installation that does not go online, so the first day online of the query surface is not in v1.0; the Legacy mount is the exception of constraint C5 of [`vision.md`](../project/vision.md).

Scope: this ADR applies to the Server profile ([`CONTEXT.md`](../../CONTEXT.md), Server profile). Undecided: how the backend authenticates a caller in the Local profile; the Product Owner settles the question before the Local profile ships ([`vision.md`](../project/vision.md), constraint C7). The scope does not accept the option "unauthenticated loopback-only surface", which this ADR rejects below, for the Local profile.

The query surface is protected from its first day online — nothing is served
unauthenticated. `app` hosts the OAuth 2.1 authorization server that is part of Spring
Security since 7.1, so every security component (authorization server, resource server,
OpenID/JWT support) is version-managed by the Spring Boot parent of the root `pom.xml` — no extra BOM. It issues
short-lived JWTs; MCP clients are public clients using PKCE and are registered statically
(Dynamic Client Registration is deprecated in the current spec revision). Spring Security
7.1's resource-server support serves the RFC 9728 protected-resource metadata natively, so
spec-conformant MCP clients can discover the authorization server without custom code.
`/mcp` and `/graphql` run as resource servers validating those JWTs at the HTTP layer,
before any in-process call reaches the query engine; TLS terminates at a reverse proxy, not
in the application. Evidence: `docs/research/mcp-integration.md`, section 7.

Binocular authenticates **Readers** (glossary): a person or agent host entitled to use the
query surface. Readers are declared in configuration — `InMemoryUserDetailsManager` fed
from `application.yaml`/environment with `{bcrypt}`-hashed passwords — are configuration,
never indexed data (glossary: Reader), and no user store or database is built. In-memory state means tokens do not
survive a restart, which is acceptable precisely because they are short-lived. Federated
login (GitHub/GitLab identities as Readers) is deferred but planned.

At implementation time, the community add-on `mcp-server-security` may replace roughly one
configuration class of wiring; it is a 0.x module, so the fallback — hand-wiring the same
on native Security 7.1 primitives — stays open and no decision here depends on it. One
early probe belongs to M1b: confirm real MCP clients (Claude Desktop, MCP Inspector) accept
purely static client registration without DCR/CIMD.

Deferred, each a named decision: authorization depth beyond authenticated read (every
Reader may read every Project), token rotation and revocation policy, and federated login.

Considered options: bare operator-provisioned bearer tokens (simplest, but no real login
and hostile to spec-conformant MCP clients — rejected); unauthenticated loopback-only
surface (rejected, security by design was chosen); a full external identity provider from
day one (heavier than needed; arrives as the federated-login deferral).
