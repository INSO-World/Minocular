---
status: accepted
---

# GraphQL engine and command-line parser: graphql-java and picocli

[ADR 0009](./0009-tech-stack.md) owns the tech stack: Kotlin, JDK 25, Spring Boot outside `core`, and Maven. This ADR records two library choices inside the tech stack of ADR 0009: the GraphQL engine of `driving/legacy` and `driving/graphql`, and the command-line parser of `driving/cli`.

Status `accepted` since 2026-12-02. On 2026-12-03 the Product Owner ruled out `spring-graphql` for `driving/graphql` as well (decision 1).

## Decision

1. **Both GraphQL modules use `graphql-java` directly, without `spring-graphql`.**
   - Decision (Product Owner, 2026-12-02): `driving/legacy` builds the frozen schema of the old backend at runtime with `graphql-java`. A Spring `@RestController` of `driving/legacy` exposes the frozen schema at `/graphQl`, including the `GET /graphQl` request that the setup wizard of `binocular-frontend-new` sends. `graphql-java` owns no server: the Spring Boot web server that `app` starts serves the HTTP, and `graphql-java` only parses and executes the queries.
   - Decision (Product Owner, 2026-12-02): the engine of `driving/graphql` uses `graphql-java` ([`driving/graphql/README.md`](../../driving/graphql/README.md)).
   - Decision (Product Owner, 2026-12-03): the engine of `driving/graphql` uses `graphql-java` directly, not through `spring-graphql`. `driving/graphql` has no transport: the query text and the variables go in, and the result comes out. The modules `web` and `mcp` mount the query contract on HTTP and on MCP ([ADR 0003](./0003-graphql-as-query-contract-with-thin-transport-mounts.md)).
2. **`driving/cli` parses the command line with `picocli`.** Decision (Product Owner, 2026-12-02): the commands `index`, `rebuild`, `source test` and `serve` parse their arguments with `picocli`. `picocli` returns the exit code that `driving/cli` sets ([`driving/cli/README.md`](../../driving/cli/README.md), section "Exit codes"). `driving/cli` owns the bridge of about 20 lines that implements the `IFactory` of `picocli` with the Spring application context. `driving/cli` does not use the `picocli-spring-boot-starter`, because the auto-configuration of the starter is stale ([`technology-compatibility.md`](../research/technology-compatibility.md), section 7).

## Considered options

- **Rejected: `spring-graphql` for the Legacy mount.** `spring-graphql` auto-configures the path `/graphql` with a schema-first convention. The Legacy mount must serve the frozen schema of the old backend at the non-standard path `/graphQl`, with the query semantics of the old backend. `graphql-java` behind a Spring `@RestController` gives `driving/legacy` control of the path and of the semantics.
- **Rejected: `spring-graphql` for `driving/graphql`** (decision of 2026-12-03). Recommendation 5 of [`technology-compatibility.md`](../research/technology-compatibility.md) proposed `spring-graphql` on Spring MVC for the designed query contract. `spring-graphql` serves the contract on its own HTTP endpoint, but `driving/graphql` has no transport, and `web` and `mcp` own the transports (decision 1). With `graphql-java` in both modules, `driving/legacy` and `driving/graphql` use one engine library in one version.
- **Rejected: Spring Shell for the CLI.** The CLI needs exact exit codes (0, 1, 2, 3, 4 and 130) and separates stdout from stderr. Spring Shell starts an interactive JLine REPL by default and needs `-Dspring.shell.interactive.enabled=false` to run one command. For an uncaught exception, Spring Shell returned exit code 1 and a stack trace of Spring Boot until an `ExitStatusExceptionMapper` bean was wired ([`technology-compatibility.md`](../research/technology-compatibility.md), recommendation 7). Spring Shell becomes an option again only if the team wants an interactive REPL.
- [ADR 0009](./0009-tech-stack.md) owns the options of the language, the framework and the build tool: TypeScript on Node.js, Java and Gradle.

## Consequences

- `driving/legacy` depends on `graphql-java` and on the Spring web starter. `driving/graphql` depends on `graphql-java`. No GraphQL library reaches `core`.
- `driving/cli` depends on `picocli`. The command `serve` starts the Spring Boot web server. The commands `index`, `rebuild` and `source test` run use cases without the web server.
- The Spring Boot BOM manages the version of `graphql-java`, and the parent `pom.xml` sets the version of `picocli`, because the BOM does not manage `picocli` ([`technology-compatibility.md`](../research/technology-compatibility.md), section 0). Renovate keeps both versions current.
- A change of the GraphQL engine of `driving/legacy` or `driving/graphql`, or of the command-line parser, needs a new ADR that supersedes this ADR.
