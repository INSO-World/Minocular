# MCP server integration research (JVM libraries for a thin driving adapter)

Researched 2026-11-10, web sources only — no code was compiled or run here (contrast
[technology-compatibility.md](./technology-compatibility.md)).
Legend: **[P]** = primary source read directly (Maven Central metadata/POMs, GitHub repo,
release notes, official spec or framework docs — inline link); **[S]** = secondary source
or our analysis; **UNVERIFIED** = not established. Scratch work lived outside the repo.

Context: we want an MCP **server** as another thin driving adapter next to GraphQL/CLI,
under a `spring-boot-starter-parent:4.1.2` parent, Kotlin 2.4.20 on JDK 25.

## 1. Official MCP Java SDK (`io.modelcontextprotocol.sdk`)

| Fact | Evidence |
|---|---|
| Latest stable **2.1.0** (released 2026-10-16); 2.2.0-M1/M2 milestones on Central (M1 2026-10-16); 1.1.x (→1.1.5) and 0.18.x (→0.18.5) lines still get fixes | [P] `repo1.maven.org/maven2/io/modelcontextprotocol/sdk/mcp/maven-metadata.xml`; [P] github.com/modelcontextprotocol/java-sdk/releases |
| Licence **MIT** (repo license API and README badge; note the MCP-org MIT→Apache-2.0 relicensing transition notice in sibling repos) | [P] `gh api repos/modelcontextprotocol/java-sdk/license`; README |
| JDK **17+** baseline; framework-free core; Reactor for async + sync façades; pluggable JSON via `mcp-json-jackson2` **and `mcp-json-jackson3`** (Jackson 3 is Boot 4's default) | [P] README badge + docs index (modelcontextprotocol.github.io/java-sdk); group listing on Central shows `mcp`, `mcp-bom`, `mcp-core`, `mcp-json-jackson2/-jackson3`, `server-servlet`, `client-jdk-http-client` |
| Transports in the SDK: **stdio** (`StdioServerTransportProvider`, "graceful shutdown support"), SSE (deprecated), **Streamable HTTP** incl. servlet-based server — no web framework required. Spring WebMVC/WebFlux transports **moved to Spring AI 2.0+** and are no longer shipped by the SDK | [P] docs `server.md` (java-sdk repo, main) |
| Server features: tools (input-schema validation, structured output, list-change notifications), resources, prompts, completions, elicitation (form + URL, client-side defaults), progress, logging, sampling, roots, icons/metadata (SEP-973); stateful and **stateless** servers; DNS-rebinding/Origin validation; pluggable authorization hooks | [P] docs index Features list; v2.0.0 release notes |
| Spec coverage: **tracks spec 2025-11-25**; conformance suite 0.1.15 — server **40/40 passed**; a preview "modern" **stateless server for spec 2026-07-28** (`io.modelcontextprotocol.modern`, passes 37 required scenarios) landed in **2.2.0-M1**, not in 2.1.0 | [P] README conformance table; v2.2.0-M1 release notes |
| Maintained "in collaboration with Spring AI"; same maintainers (Tzolov et al.) | [P] repo description + README Team |

From Kotlin: plain Java library — usable via ordinary JVM interop (suspend/Flow would be
hand-written on top); the async API is Reactor `Mono`/`Flux`. No official Kotlin guidance.
[S]; the ergonomic Kotlin option is the Kotlin SDK (§2).

## 2. Kotlin MCP SDK — `io.modelcontextprotocol:kotlin-sdk`

The JetBrains-hosted prototype `JetBrains/mcp-kotlin-sdk` is **archived** (pushed 2024-12);
the maintained repo is **modelcontextprotocol/kotlin-sdk** ("maintained in collaboration
with JetBrains"), active (pushed 2026-11-09). Coordinates: `io.modelcontextprotocol:kotlin-sdk`
(+ `-client`, `-server`). [P] GitHub repos + README Installation.

- Latest **0.16.0** (2026-10-27), regular ~monthly cadence; **Apache-2.0** with the
  project-wide MIT→Apache transition notice. [P] Central metadata `io/modelcontextprotocol/kotlin-sdk`; releases; LICENSE text.
- Kotlin **Multiplatform** (JVM 11+, Native, JS, Wasm), Kotlin **2.2+**, coroutine-native
  APIs, Ktor client/server for HTTP transports; transports stdio, Streamable HTTP,
  WebSocket, SSE **deprecated** in 0.16.0; server features incl. tools, resources, prompts,
  completions, elicitation, logging, pagination; experimental 2026-07-28 discovery types
  (SEP-2575) added 0.16.0. [P] README + 0.16.0 release notes.
- Maturity vs Java SDK: still **0.x** with breaking changes between minors (0.16.0 moved
  0.9.0–0.13.0 deprecations to ERROR); no published conformance-suite results; no Spring
  integration; unique selling point is multiplatform + coroutines, irrelevant for a
  Boot-composed JVM adapter. [S]

## 3. Spring AI MCP server support × Spring Boot 4 — the critical question

**Answer: Spring AI 2.0.x is built for Spring Boot 4.1 and is compatible with our 4.1.2
parent. The 1.1.x line is Boot 3.5-only and must not be used with Boot 4.1.2.**

| Line | Boot compatibility | Evidence |
|---|---|---|
| Spring AI **1.1.x** (→1.1.8, 2026-06-12) | built on Boot **3.5.x** — `spring-ai-starter-mcp-server-webmvc:1.1.8` depends on `spring-boot-starter-web:3.5.15` | [P] POM on Central |
| Spring AI **2.0.0** (GA 2026-06-12) | release notes: "Upgrade to Spring Boot 4.1.0", "Upgrade to MCP SDK 2.0.0" | [P] github.com/spring-projects/spring-ai/releases/tag/v2.0.0 |
| Spring AI **2.0.2** (latest stable, 2026-10-23) | `spring-ai-starter-mcp-server-webmvc:2.0.2` depends on `spring-boot-starter-web:**4.1.2**` — exactly our parent | [P] POM on Central |
| Spring AI **2.1.0-RC2** (2026-11-05) in progress | same 2.x line | [P] releases |

Starters (docs for 2.0.x): `spring-ai-starter-mcp-server` (**stdio**,
`spring.ai.mcp.server.stdio=true`), `spring-ai-starter-mcp-server-webmvc` and
`-webflux` with `spring.ai.mcp.server.protocol=STREAMABLE | SSE(deprecated since 2.0.0) |
STATELESS`; `@McpTool`/`@McpResource` annotations + auto-configuration; sync/async mode;
Spring AI also now hosts the Spring transports and an "MCP Security" add-on
(`mcp-server-security`, OAuth2). The docs warn: *"The HTTP-based server transports …
expose an unauthenticated JSON-RPC endpoint by default."* [P/S] docs.spring.io/spring-ai
2.0.x MCP server boot-starter page. Note: `spring-ai-starter-mcp-server-servlet` does not
exist; the servlet transport stays in the Java SDK itself. [P] Central probes.

## 4. Stdio MCP server pitfalls on the JVM

- **Spec rule**: the server *"MUST NOT write anything to its `stdout` that is not a valid
  MCP message"*; logging belongs on `stderr` (which the 2026-07-28 revision even names as
  the migration path for the deprecated MCP logging utility). [P] spec transports + deprecated-features registry.
- **Spring Boot banner** goes to `System.out` unless `spring.main.banner-mode=log|off`. [P] Boot docs (SpringApplication, "Customizing the Banner").
- **Logging to stdout**: Logback's `ConsoleAppender` (Boot's default `CONSOLE` appender)
  writes to `System.out`; for a stdio profile point it at `System.err`
  (`<target>System.err</target>`) — a documented ConsoleAppender option, not Boot-specific. [S/P] logback appenders manual; UNVERIFIED as a tested setup here.
- **Known live pitfall**: spring-ai issue #3472 (open, "MCP Server stdio Communication
  Polluted by Maven Build Logs when using `spring-boot:run`") — the launcher, not just the
  app, can pollute stdout; run the stdio server as a plain `java -jar`, not under
  `spring-boot:run`. [P] github.com/spring-projects/spring-ai/issues/3472.
- **Lifecycle**: stdio ends when the client closes stdin (spec sequence diagram); the Java
  SDK transports advertise graceful-shutdown support and servers expose
  `closeGracefully()` — wire that into bean destruction/`@PreDestroy` plus a JVM shutdown
  hook. [P] java-sdk docs/release notes; wiring pattern [S].
- **Co-hosting stdio with a web app in one process**: the spec treats stdio as a
  client-spawned subprocess contract for one server; nothing forbids the same JVM also
  listening on HTTP, but every byte on stdout across the *whole* process must be protocol
  (banner, `println`s, third-party libs writing to stdout, `spring-boot:run` all break it).
  For Binocular: either run stdio as its own command/profile with
  `spring.main.web-application-type=none` (and `banner-mode=off`, logging on stderr), or
  serve Streamable HTTP from the existing web app and skip stdio. Analysis [S]; no primary
  source states this directly.

## 5. MCP spec state, November 2026

- Current spec revision is **2026-07-28** (per-request version negotiation via `_meta`,
  mandatory `server/discover` RPC, stateless-first Streamable HTTP paradigm); previous
  revision 2025-11-25 is what the Java SDK 2.1.0 implements. [P] modelcontextprotocol.io/specification/versioning.
- Transports: the protocol defines **stdio** and **Streamable HTTP**; stdio is what
  clients "SHOULD support whenever possible". The older **HTTP+SSE transport
  (2024-11-05) is Deprecated** (SEP-2596, migration path = Streamable HTTP, earliest
  removal clocked); the 2026-07-28 revision additionally deprecated **Roots, Sampling,
  MCP-level Logging and Dynamic Client Registration**. [P] spec transports page + deprecated-features registry.
- **Authorization (for remote/HTTP servers)** is OPTIONAL per spec; when used: OAuth 2.1,
  Protected Resource Metadata (RFC 9728) mandatory on servers, AS metadata / OIDC discovery,
  PKCE (S256) and RFC 8707 `resource` parameter mandatory, Client ID Metadata Documents
  (CIMD) the preferred registration route, DCR deprecated for back-compat. Stdio servers
  "SHOULD NOT" follow this spec — credentials come from the environment. Recording a
  **deliberate deferral** of remote/OAuth support costs nothing now; an eventual Streamable
  HTTP deployment will need at least RFC 9728 + audience-validated tokens (or an authenticating
  reverse proxy). [P] spec 2025-11-25 authorization page.

## 6. Production JVM tools shipping an MCP server — what they picked

| Project | MCP server built with | Evidence |
|---|---|---|
| **Apache Solr** (`apache/solr-mcp`, official) | Spring AI starter `spring-ai-starter-mcp-server-webmvc` on **Spring Boot 4.1.1** + Spring AI **2.0.1** + MCP Java SDK **2.0.1** + `mcp-server-security:0.1.14` + OAuth2 resource server | [P] `gradle/libs.versions.toml` (live proof of Spring AI 2.0.x on Boot 4.1) |
| **Snowstorm-lite** (IHTSDO, SNOMED CT tooling) | `spring-ai-starter-mcp-server-webmvc:1.1.8` (Boot 3.5 line) | [P] `pom.xml` on default branch |
| More starter users on Boot 3.x (code search hits, e.g. `agnitas-org/openemm` groupware) | `spring-ai-starter-mcp-server*` | [S] GitHub code search, poms not read individually |
| Counter-example: `elastic/mcp-server-elasticsearch` (often cited as a JVM example) is **Rust** (`Cargo.toml`), not JVM | — | [P] repo file list |

The Java SDK itself is also the substrate of Spring AI's starters, so "Java SDK vs Spring
AI" is largely one ecosystem (shared maintainers, Spring AI = Spring Boot layer on top). [P] java-sdk README/docs.

## UNVERIFIED

1. Nothing above was compiled or run — no [T] evidence in this file; version compatibility
   is read from POMs and release notes, not from a build in this repo.
2. Kotlin ergonomics/nullability/interop quality of the Java SDK from Kotlin (no official
   Kotlin guidance exists).
3. A tested recipe for running Spring AI's stdio starter inside Boot 4.1.2
   (banner/log-to-stderr config is the documented ingredients, not a verified combo;
   spring-ai #3472 shows stdio pollution issues are still open).
4. Kotlin SDK conformance-suite validation status (none published).
5. Practical effect of the MCP-org MIT→Apache-2.0 relicensing transition on the two SDKs'
   combined dependency graph (mixed MIT/Apache fragments).
6. Which library IntelliJ IDEA's built-in MCP server uses (not checked).
7. Spring AI 2.1.0 GA date and whether the 2.0.x line keeps following Boot 4.1.x patches.
8. Java SDK 2.2.0 GA timing for production use of the 2026-07-28 "modern" stateless server.
9. Nothing in §7 was compiled or run either; all compatibility claims are POM/BOM/bytecode
   reads, not a build in this repo.
10. Exact SAS 7.1.2 release date (only the Central metadata timestamp 2026-10-22 was seen).
11. Whether plain SAS 7.1.x natively implements RFC 8707 Resource Indicators (populating
    `aud` from the `resource` parameter) — `mcp-authorization-server` advertises adding it,
    which implies SAS alone does not; not confirmed against SAS docs/source.
12. `mcp-server-security:0.1.14` is built against Boot 4.1.0/Security 7.1.0; running it on
    4.1.2/7.1.2 is expected (patch-level) but not tested here.
13. PRM/metadata URL behaviour behind our reverse proxy: the RFC 9728 document and
    `WWW-Authenticate` resource_metadata URL must carry the public canonical URL; how SAS +
    the PRM filter behave with `X-Forwarded-*`/proxy rewrites is untested.
14. Whether real MCP clients (Claude Code, Cursor, Inspector) accept a **statically
    registered** public client with no DCR and no CIMD without prompting errors — the
    spec deprecates DCR but live-client tolerance of pure static registration is unverified.
15. apache/solr-mcp proves `mcp-server-security` on Boot 4.1 **with an external IdP**
    (Keycloak/Auth0 docs); it is not evidence of the SAS-in-same-app combo — that combo's
    only live proof is mcp-security's own integration-test CI, not a third party.

## Recommendation input

Viable on `spring-boot-starter-parent:4.1.2`, concretely:

1. **Plain MCP Java SDK 2.1.0** (`io.modelcontextprotocol.sdk:mcp` + `mcp-bom`, pick
   `mcp-json-jackson3`) — framework-free, MIT, JDK 17+, conformance-passed; wire the server
   by hand in the `driving/mcp` adapter and compose it in `app`. Best fit for the hexagonal
   rule "adapters are thin, core stays framework-free"; no Spring auto-config either way.
   Spec 2025-11-25 today; 2026-07-28 arrives via the SDK's 2.2.x line.
2. **Spring AI 2.0.2 MCP server starters** — now safe: built against Boot 4.1.2 itself;
   buys `@McpTool` annotations, auto-config and Streamable HTTP transports (webmvc/webflux).
   **Never Spring AI 1.1.x** on this parent (Boot 3.5 line).
3. **Kotlin SDK 0.16.0** — only if coroutine-native, Ktor-based HTTP or multiplatform is
   wanted; 0.x churn and no conformance validation make it the weakest bet for a production
   adapter today.

Stay-UNVERIFIED highlights: nothing built here (all [P]/[S]); stdio-inside-Boot hygiene
needs a small spike (banner off, logback → stderr, no `spring-boot:run`); defer remote
authorization (OAuth) as a recorded decision; if stdio and HTTP must both exist, prefer
stdio as a separate command/profile, not sharing stdout with a web app.

## 7. Security layer (follow-up component check for ADR-0004)

Researched 2026-11-10; same legend, same "nothing was executed" caveat (UNVERIFIED 9–15).
Question set: SAS on Boot 4.1, Spring Security 7 and RFC 9728, Spring AI's
`mcp-server-security`, config-only Readers, JWT resource serving.

### 7.1 Spring Authorization Server on Boot 4.1 — yes, it *is* Spring Security now

| Fact | Evidence |
|---|---|
| SAS was **merged into the Spring Security project**: old repo `spring-projects/spring-authorization-server` redirects to `spring-attic/spring-authorization-server`, archived 2026-08-26; the 1.5.x line (→1.5.8) there is the Boot 3/Spring Security 6 line and the end of that repo. Current releases carry SCM url `github.com/spring-projects/spring-security` | [P] github.com/spring-attic/spring-authorization-server (archive banner + releases); [P] `spring-security-oauth2-authorization-server-7.1.2.pom` on Central |
| Coordinates unchanged: `org.springframework.security:spring-security-oauth2-authorization-server`; latest stable **7.1.2** (Central metadata lastUpdated 2026-10-22; 7.2.0-RC1 in flight); 7.1.2 depends on spring-security 7.1.2, spring-core 7.0.10, **Jackson 3** (`tools.jackson.core`) | [P] `repo1.maven.org/maven2/org/springframework/security/spring-security-oauth2-authorization-server/maven-metadata.xml` + 7.1.2 POM |
| **Boot 4.1.2 manages it natively**: `spring-boot-dependencies:4.1.2` sets `spring-security.version=7.1.2`, imports `spring-security-bom` (which includes the authorization-server artifact), and lists starters `spring-boot-starter-security-oauth2-authorization-server` (and the legacy `-oauth2-authorization-server` name) | [P] `spring-boot-dependencies-4.1.2.pom` + `spring-security-bom-7.1.2.pom` on Central |
| Docs live under Spring Security 7.1.2: "OAuth 2.1 Authorization Server" chapter (Getting Started / Configuration Model / Core Model / Protocol Endpoints); feature table lists client auth `none` (public clients) and **PKCE (RFC 7636)** | [P] docs.spring.io/spring-security/reference/servlet/oauth2/authorization-server/ |

### 7.2 RFC 9728 is native in Spring Security 7.1 — no hand-written JSON needed

| Fact | Evidence |
|---|---|
| `spring-security-oauth2-resource-server:7.1.2` ships `OAuth2ProtectedResourceMetadata` (model), `OAuth2ProtectedResourceMetadataClaimAccessor`, and **`OAuth2ProtectedResourceMetadataFilter`** whose constant `DEFAULT_OAUTH2_PROTECTED_RESOURCE_METADATA_ENDPOINT_URI` = `/.well-known/oauth-protected-resource` (verified by `unzip`/`strings` on the jar) | [P] jar on Central |
| `spring-security-config:7.1.2` ships `OAuth2ResourceServerConfigurer$ProtectedResourceMetadataConfigurer`; docs page **"Protected Resource Metadata"** documents `.oauth2ResourceServer(r -> r.protectedResourceMetadata(p -> p.protectedResourceMetadataCustomizer(...)))` serving the RFC 9728 §3 response, no extra dependency | [P] jar; [P] docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/protected-resource-metadata.html |
| Related discovery: SAS already serves AS metadata (RFC 8414) via `OAuth2AuthorizationServerMetadataEndpointFilter`, and OIDC provider metadata, in the same 7.1.2 artifact | [P] jar listing (7.1.2) |

So the MCP client discovery chain (401 → `WWW-Authenticate: resource_metadata=` → PRM →
`authorization_servers` → AS metadata → PKCE token) is all first-party Spring; only the
`WWW-Authenticate` pointer and proxy-absolute URLs need wiring care (UNVERIFIED 13).

### 7.3 `mcp-server-security` — what it really is

| Fact | Evidence |
|---|---|
| Real coordinates **`org.springaicommunity:mcp-server-security`** (Spring AI *Community* org, Apache-2.0) — not hosted in spring-projects/spring-ai; repo `spring-ai-community/mcp-security` ("Spring Security Configuration for MCP"), active (pushed 2026-09-20); latest **0.1.14** (2026-08-06); README: **0.1.x targets Spring AI 2.0.x only** | [P] Central metadata + 0.1.14 POM; GitHub repo API; README banner |
| POM description: "Security extras for Spring AI MCP Servers, including **protected resource metadata**, and **resource identifier validation**"; compiles against Security 7.1.0/spring-core 7.0.8; `mcp-core` and resource-server deps are *provided* — it is an add-on to plain Spring Security, **no dependency on SAS** and no IdP requirement | [P] 0.1.14 POM |
| `McpServerOAuth2Configurer.mcpServerOAuth2()` (source read) does: JWT resource-server wired from an **issuer URI**, registers Security 7.1's native `protectedResourceMetadata(...)` endpoint (7.2) with `authorizationServer(issuer)` + resource name, sets a `BearerResourceMetadataTokenAuthenticationEntryPoint` (401 with resource_metadata pointer), optional `validateAudienceClaim(true)` via `AudienceValidationJwtDecoder` (RFC 8707 audience), optional `sessionBinding`, Origin/Host validation (WebMVC OAuth2; WebFlux gets origin validation only); optional sibling `mcp-server-security-spring-boot` auto-configures a chain from just `spring.security.oauth2.resourceserver.jwt.issuer-uri` | [P] McpServerOAuth2Configurer.java (main); README |
| Sibling modules for the other sides: `mcp-client-security` (client-side OAuth2 incl. PRM discovery, `resource=` param, DCR/CIMD) and `mcp-authorization-server` / `-spring-boot`: `McpAuthorizationServerConfigurer` + Boot-property client registration mapped into **`InMemoryRegisteredClientRepository`** (`spring.security.oauth2.authorizationserver.client.*`), DCR on/off, CIMD; advertises adding "the RFCs relevant to MCP … such as DCR and **Resource Indicators**" (UNVERIFIED 11: whether that means plain SAS lacks RFC 8707) | [P] README "Authorization Server"; McpAuthorizationServerAutoConfiguration.java |
| Known limitations (README): SSE transport unsupported; OAuth2/API-key server auth **WebMVC-only**; JWT-only (no opaque tokens) — all fine for our Streamable-HTTP-webmvc + JWT plan | [P] README |
| **solr-mcp wiring** (Boot 4.1.1 + Spring AI 2.0.1 + `mcp-server-security:0.1.14` + `spring-boot-starter-oauth2-resource-server`, no SAS — external IdP via its Keycloak/Auth0 docs): `@Profile("http")` filter chain permits `/mcp` at the URL layer and gates tools with `@PreAuthorize` (the "secure the tool calls" pattern), then `.with(McpServerOAuth2Configurer.mcpServerOAuth2(), m -> m.authorizationServer(issuerUrl).resourcePath("/mcp").validateAudienceClaim(true))`; CORS restricted to the MCP headers/methods | [P] `gradle/libs.versions.toml`, `src/main/java/org/apache/solr/mcp/server/security/HttpSecurityConfiguration.java`, docs/security/ |

### 7.4 Config-only Readers and static clients, no database — confirmed

| Fact | Evidence |
|---|---|
| Boot 4.1.2 itself builds an **`InMemoryUserDetailsManager`** from `spring.security.user.{name,password,roles}`, accepting an injected `PasswordEncoder` (`UserDetailsServiceAutoConfiguration`, read at tag v4.1.2) — hashed Reader passwords = declare a `{bcrypt}`-prefixed value with Boot's default `DelegatingPasswordEncoder` (`{id}`-prefix scheme) | [P] spring-boot tag v4.1.2 `module/spring-boot-security/.../UserDetailsServiceAutoConfiguration.java`, `SecurityProperties.java` |
| SAS client stores are pluggable and the docs' in-memory option is **`InMemoryRegisteredClientRepository`** ("Core Model / Components"); public clients (`clientAuthenticationMethod: none`) + PKCE are listed SAS features; `RegisteredClient.requireProofKey()` enforces PKCE per client | [P] docs.spring.io SAS 7.1.2 core-model-components + feature table; [S] standard API |
| End-to-end proof of the whole shape (all in one Boot app, properties only): mcp-security's README authz-server example registers a static client (incl. `client-authentication-methods: ["none"]`, redirect URIs for MCP Inspector and Claude Code) plus a single configured user via `spring.security.user` + formLogin, with the mapper producing an `InMemoryRegisteredClientRepository` — no database anywhere | [P] README "Authorization Server"; McpAuthorizationServerAutoConfiguration.java |
| SAS's own starter on Boot 4.1.2 = `spring-boot-starter-security-oauth2-authorization-server` (§7.1); `InMemoryOAuth2AuthorizationService` is the default token store — no DB, but granted tokens/refresh tokens die on restart (fine for short-lived access JWTs; noted as caveat, not UNVERIFIED) | [P] Boot 4.1.2 BOM; [S] SAS default |

### 7.5 Short-lived SAS JWTs validated by the stock resource-server starter

Standard properties, no custom code: `spring.security.oauth2.resourceserver.jwt.issuer-uri`
(resolves issuer + jwks, validates `iss`) or explicit `jwk-set-uri`; the starter is managed
by Boot 4.1.2 (solr-mcp uses exactly it on 4.1.1). The mcp-security quick start is the same
property with a SAS issuer (`issuer-uri=http://localhost:9000`) — i.e. the SAS-issues-JWTs →
`/mcp`-and-`/graphql`-validate-jwt path is the documented, sample-tested default combo.
Audience (`aud`) validation is **opt-in** and needs SAS/`mcp-authorization-server` to
populate `aud` from the RFC 8707 `resource` parameter (UNVERIFIED 11). [P] Boot 4.1.2 BOM;
[P] solr-mcp libs.versions.toml; [P] mcp-security README + quick-start sample.

**Go/no-go for ADR-0004:**

- **Confirmed viable on Boot 4.1.2 (all versions managed by the parent):** `app` = Spring Authorization Server **7.1.2** (`spring-boot-starter-security-oauth2-authorization-server`, in-memory users + `InMemoryRegisteredClientRepository` static clients, public client + PKCE) issuing short-lived JWTs; `/mcp` + `/graphql` as resource servers on `spring-boot-starter-oauth2-resource-server` (issuer/jwks validation); **RFC 9728 served natively** by Spring Security 7.1 (`protectedResourceMetadata` DSL + filter) — no hand-rolled JSON, no database, no external IdP.
- **Viable with caveats:** `org.springaicommunity:mcp-server-security:0.1.14` (+ optional `-spring-boot`) to wire MCP-specific OAuth2 — it layers on native Security 7.1 (confirmed by source read), is proven on Boot 4.1.1 by solr-mcp, and matches Spring AI 2.0.x; caveats: community-run 0.x project, WebMVC-only for OAuth2, built against 4.1.0/7.1.0 (patch gap), and audience/resource-indicator enforcement lives in its sibling `mcp-authorization-server` — adopt it or accept `validateAudienceClaim(false)` while plain-SAS `aud` support stays unverified.
- **Fallback (none needed wholesale):** if the community module stalls, drop it and hand-wire what it adds on top of native primitives (PRM customizer + `WWW-Authenticate` entry point + JWT decoder, ~one config class); an external IdP (Keycloak/Auth0, the solr-mcp route) stays the heavyweight alternative, and DCR/CIMD support in clients is the one spec-side risk to probe early (UNVERIFIED 14).
