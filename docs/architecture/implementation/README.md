# Implementation

Granularity: the technical shape of the backend, as one index of technical topics. This page owns the sections "Package names" and "Configuration properties". Each row of the table "Technical topics" names the single home of one topic and the status of the topic; this page restates no rule of another home. The rules of each domain area of `core` are in [`domains/`](../domains/README.md).

## Top-level shape

- One Maven reactor: the parent [`pom.xml`](../../../pom.xml) inherits `spring-boot-starter-parent` and holds every version. The Maven modules and their dependency edges are [`modules.md`](../modules.md).
- `app` is the only deployable and the composition root ([`modules.md`](../modules.md), the decision "One composition root").

## Tech stack

[ADR 0009](../../adr/0009-tech-stack.md) owns the tech stack: Kotlin, JDK 25, Spring Boot outside `core`, and Maven. The diagram below shows the layers of the backend, the technology of each layer and the role of each module. The table "Technical topics" names the tools of the build, the tests and CI. [`modules.md`](../modules.md) owns the list of modules, their dependency edges, the structural decisions, the ports of each module and the test-scope dependencies on `core-testkit`. The README of each module owns the technology of the module.

### Layers and calls

An arrow shows the direction of a call. The table below the diagram "Adapters and core" of [`modules.md`](../modules.md) names the ports of each call. The box of `app` holds every module that `app` wires; [`modules.md`](../modules.md) lists the direct edges from `app`. `core` runs in the JVM of `app`, but outside the Spring Boot application. An arrow of [`modules.md`](../modules.md) is a compile dependency, so [`modules.md`](../modules.md) draws the arrow from a driven adapter to `core`, and this diagram draws the arrow from `core` to the driven adapter.

```mermaid
flowchart TB
    subgraph consumers["Consumers outside the backend"]
        direction LR
        terminal["user in a terminal"]
        frontend["binocular-frontend-new<br/>in a browser"]
        intellij["IntelliJ plugin"]
        agents["agent hosts"]
    end

    subgraph jvm["app: the only deployable and the composition root, one jar in a JVM of JDK 25"]
        subgraph drivingL["Driving adapters: Kotlin and Spring Boot"]
            direction LR
            cli["driving/cli<br/>starts, cancels and follows<br/>Indexing Runs, exit codes<br/>picocli"]
            legacy["driving/legacy<br/>frozen GraphQL schema<br/>of the old backend<br/>HTTP at /graphQl<br/>graphql-java<br/>Proposal, goal G9:<br/>Legacy export at<br/>GET /api/db-export, v1.1"]
            web["driving/web<br/>HTTP mount at /graphql<br/>Proposal, ADR 0004:<br/>resource server that<br/>checks the JWT of a Reader"]
            mcp["driving/mcp<br/>MCP mount, Streamable HTTP<br/>Spring AI, v2.0<br/>Proposal, ADR 0004:<br/>resource server that<br/>checks the JWT of a Reader"]
            graphql["driving/graphql<br/>query contract:<br/>GraphQL schema SDL<br/>and engine on graphql-java<br/>no transport"]
        end

        subgraph coreL["core: Kotlin, no framework"]
            core["domain model, use cases and ports<br/>java.time.Clock, Instant in UTC<br/>kotlinx.coroutines"]
        end

        subgraph appL["app: Spring Boot"]
            appnode["commands index and serve<br/>Project and Source configuration<br/>Proposal, ADR 0004: OAuth 2.1<br/>authorization server<br/>of Spring Security<br/>Proposal, ADR 0006: export command,<br/>Pseudonymization key and switches<br/>Proposal, goal G9: command<br/>that writes the Legacy export<br/>through driving/legacy"]
        end

        subgraph drivenL["Driven adapters: Kotlin and Spring Boot"]
            direction LR
            gix["indexer/git/gix<br/>the only git indexer:<br/>VCS and diff hunks<br/>gitoxide, written in Rust<br/>Kotlin binding by UniFFI"]
            github["indexer/github<br/>ITS and CI"]
            gitlab["indexer/gitlab<br/>ITS and CI"]
            http["indexer/http<br/>HTTP client setup,<br/>pagination, rate limits<br/>and retries"]
            sql["infrastructure/sql<br/>Exposed, Flyway, sqlite-jdbc<br/>portable database file:<br/>deferred decision"]
            arango["infrastructure/arangodb<br/>ArangoDB Java driver<br/>deprecated, read-only"]
        end
    end

    subgraph external["External systems"]
        direction LR
        gitrepo["git repositories"]
        ghapi["GitHub API"]
        glapi["GitLab API"]
        sqlite[("SQLite file<br/>PostgreSQL only when<br/>SQLite shows a problem")]
        arangodb[("ArangoDB store<br/>of the old backend")]
    end

    terminal --> cli
    frontend --> legacy
    intellij --> web
    agents --> mcp

    web --> graphql
    mcp --> graphql
    cli --> core
    graphql --> core
    legacy --> core

    core --> gix
    core --> github
    core --> gitlab
    core --> sql
    core --> arango
    core --> appnode

    github --> http
    gitlab --> http

    gix --> gitrepo
    http --> ghapi
    http --> glapi
    sql --> sqlite
    arango --> arangodb
```

Undecided: the HTTP client library of `indexer/http`; the first issue that adds code to `indexer/http` settles the question. [ADR 0010](../../adr/0010-graphql-engine-and-cli-parser.md) owns two library choices: `driving/cli` uses picocli, and `driving/legacy` and `driving/graphql` use graphql-java without spring-graphql.

## Package names

Decision (Product Owner, 2026-11-23; kickoff item D12 of [`kickoff.md`](../../project/kickoff.md)):

1. Every package starts with `at.ac.inso.busy.binocular`, followed by the path of the Maven module with dots instead of slashes. Examples: `core` gives `at.ac.inso.busy.binocular.core`, `indexer/git/gix` gives `at.ac.inso.busy.binocular.indexer.git.gix`, `infrastructure/sql` gives `at.ac.inso.busy.binocular.infrastructure.sql`, `driving/graphql` gives `at.ac.inso.busy.binocular.driving.graphql`, and `app` gives `at.ac.inso.busy.binocular.app`. The one exception is `core-testkit`, whose packages start with `at.ac.inso.busy.binocular.testkit`, because a package name cannot contain a hyphen.
2. Inside `core`, the next segment is the domain area, then the layer package of [`core/README.md`](../../../core/README.md), section "Rules inside `core`". Example: `at.ac.inso.busy.binocular.core.indexing.application.port.inbound.StartIndexingRun`.
3. Inside an adapter, the code that maps a provider type or a store type to a type of `core` lives in the package `mapping`, and the classes that bind configuration properties live in the package `config` (section "Configuration properties"). Example: `at.ac.inso.busy.binocular.indexer.github.mapping`. An adapter may have further packages.
4. PIT mutates only the classes in `at.ac.inso.busy.binocular.core` and in every package `mapping` ([`engineering-practices.md`](../../project/engineering-practices.md), section "Testing"); the parent [`pom.xml`](../../../pom.xml) sets the PIT target classes to these packages.

## Configuration properties

Decision (Product Owner, 2026-11-30; a part of kickoff item D11 of [`kickoff.md`](../../project/kickoff.md)): every setting of Binocular goes through a config class and through the metadata file of its module. A **config class** is a Kotlin class with the annotation `@ConfigurationProperties` of Spring Boot. The **metadata file** of a module is `src/main/resources/META-INF/additional-spring-configuration-metadata.json`.

1. A config class lives in the package `config` of the module that uses its properties. A property that only one adapter uses belongs to that adapter, for example to `at.ac.inso.busy.binocular.indexer.github.config`. A property that `core` uses, or that more than one module uses, belongs to `at.ac.inso.busy.binocular.app.config`. `core` and `core-testkit` hold no config class ([`core/README.md`](../../../core/README.md), section "Rules inside `core`", rule 4).
2. The metadata file of the module holds one entry for each property of the config classes of the module, with `name`, `type`, `description` and, when the property has a default value, `defaultValue`. The contributors write the metadata file by hand, because the annotation processor of Spring Boot needs kapt in Kotlin. The format is in the Spring Boot documentation: [metadata format](https://docs.spring.io/spring-boot/specification/configuration-metadata/format.html) and [manual hints](https://docs.spring.io/spring-boot/specification/configuration-metadata/manual-hints.html).
3. A pull request that adds, renames or removes a property changes the config class and the metadata file of the module together. A test of the module fails when a property of a config class has no entry in the metadata file.
4. A class outside the package `config` receives each setting as a Kotlin value in its constructor. No class reads a setting with `@Value`, with the `Environment` of Spring, with `System.getenv` or with `System.getProperty`. A secret, such as an access token, reaches a config class through a placeholder in the configuration of the Operator, for example `${BINOCULAR_GITHUB_TOKEN}`.

Example: the config class `LegacyProperties` in `at.ac.inso.busy.binocular.driving.legacy.config` binds the property `binocular.legacy.default-project`, and the metadata file of `driving/legacy` holds the entry below.

```json
{
  "properties": [
    {
      "name": "binocular.legacy.default-project",
      "type": "java.lang.String",
      "description": "Id of the Project that the Legacy mount also serves at /graphQl."
    }
  ]
}
```

Decision (Product Owner, 2026-12-02; kickoff items D5 and D11): the namespace of every Binocular setting is `binocular.*`. The Operator declares the Projects under `binocular.projects[]`; each Project has an `id` and a list `sources[]`; each Source has an `id`, a `kind` (`vcs`, `its` or `ci`), a `provider`, and a `url`. A git Source adds `clone`, the path of the mirror clone the Operator maintains ([`indexer/git/CONTEXT.md`](../../../indexer/git/CONTEXT.md)), and `refs`, a list of glob patterns over the full ref name that selects the Refs ([`project.md`](../domains/project.md), section "The Ref selection"). An ITS or CI Source adds `api-base-url` and `token`, the token always as an environment placeholder such as `${BINOCULAR_GITHUB_TOKEN}`. A Project adds `default-branch`, the branch the Legacy mount answers active ([`vcs.md`](../domains/vcs.md), section "Deviations from the Legacy backend"). Each module reads only the part below its own name, for example `binocular.sql.*` and `binocular.legacy.*`. Spring owns `server.address` and `server.port`. Only `app` ships an `application.yaml`, and it holds only properties of Spring, because Spring Boot loads one of several `application.yaml` files on the class path and ignores the others without a warning. `app/CONTEXT.md` owns the namespace and the meaning of a profile. Example:

```yaml
binocular:
  sql:
    file: /data/binocular.db
  legacy:
    default-project: binocular
  projects:
    - id: binocular
      default-branch: main
      sources:
        - id: binocular-git
          kind: vcs
          provider: git
          url: https://github.com/INSO-World/Binocular.git
          clone: /data/clones/binocular.git
          refs: ["refs/heads/*"]
        - id: binocular-issues
          kind: its
          provider: github
          url: https://github.com/INSO-World/Binocular
          api-base-url: https://api.github.com
          token: ${BINOCULAR_GITHUB_TOKEN}
```

Undecided: which tools read the metadata file. The Spring Boot documentation says that the annotation processor merges the metadata file into `META-INF/spring-configuration-metadata.json` ([annotation processor](https://docs.spring.io/spring-boot/specification/configuration-metadata/annotation-processor.html)), and Binocular runs no annotation processor. The first pull request that adds a metadata file checks the completion in IntelliJ and states the result.

## Technical topics

| Topic | Home | Status on 2026-12-03 |
|---|---|---|
| Tech stack: Kotlin, JDK 25, Spring Boot outside `core`, Maven | [ADR 0009](../../adr/0009-tech-stack.md) (kickoff item D3) | Decided on 2026-12-02; built. |
| Asynchronous work: Kotlin coroutines in `core`, blocking ports, no proxy of Spring (`@Async`, `@Transactional`, `proxyBeanMethods`) | [ADR 0009](../../adr/0009-tech-stack.md), decisions 3 and 5; rule 9 of [`core/README.md`](../../../core/README.md), section "Rules inside `core`" | Decided on 2026-12-02. |
| Libraries of the driving adapters: graphql-java in `driving/legacy` and `driving/graphql`, picocli in `driving/cli` | [ADR 0010](../../adr/0010-graphql-engine-and-cli-parser.md) | Decided on 2026-12-02; spring-graphql ruled out for `driving/graphql` on 2026-12-03. |
| Maven modules and their dependency edges | [`modules.md`](../modules.md); [ADR 0001](../../adr/0001-hexagonal-architecture-single-core.md) | Decided. |
| The five structural decisions of the modules: one query surface, one module per Provider, one git indexer, ArangoDB deprecated and read-only, one composition root | [`modules.md`](../modules.md), section "Structural decisions"; [ADR 0003](../../adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md) for the query surface | Decided, except the exception of `legacy` from the one query surface, which is a Proposal. |
| Gates that check the module boundaries | The Maven Enforcer rules `enforce-core-purity` in `core/pom.xml` and `enforce-layer-rules` in `driving/pom.xml`, `indexer/pom.xml` and `infrastructure/pom.xml` | Built. |
| Gate that checks the Java and Maven versions | The Maven Enforcer rule `enforce-environment` in the parent `pom.xml` | Built. |
| Layering inside `core` | [`core/README.md`](../../../core/README.md), section "Rules inside `core`" (kickoff item D10) | Decided on 2026-11-23; built on 2026-11-23 as `ArchitectureRules` in the tests of `app`. |
| Package names | Section "Package names" above (kickoff item D12) | Decided on 2026-11-23; built on 2026-11-23 as `ArchitectureRules` in the tests of `app`, except rule 3. |
| CI pipeline on GitHub Actions, and the dependency updates by Renovate | [`ci.yml`](../../../.github/workflows/ci.yml) and [`docs.yml`](../../../.github/workflows/docs.yml); [`renovate.jsonc`](../../../.github/renovate.jsonc); [`engineering-practices.md`](../../project/engineering-practices.md), sections "Testing" and "Documentation freshness" | Built on 2026-11-23; the documentation checks built on 2026-12-01. |
| Error model | [ADR 0007](../../adr/0007-error-model.md) (kickoff item D9) | Decided on 2026-11-23. |
| Configuration properties and profiles | Section "Configuration properties" above; [`app/CONTEXT.md`](../../../app/CONTEXT.md) for the namespace and the profiles | The config classes and the metadata file: decided on 2026-11-30. The namespace `binocular.*`, the shape of a Project and a Source, the one `application.yaml` of `app` and the meaning of a profile: decided on 2026-12-02 (kickoff items D5 and D11). Undecided: which tools read the metadata file; the section "Configuration properties" above names the trigger. |
| Time: the injected `Clock` and `Instant` in UTC | [`core/README.md`](../../../core/README.md), section "Rules inside `core`", rules 5 and 6 | Decided on 2026-11-23. |
| Logging: `core` reports through the run snapshot | [`core/README.md`](../../../core/README.md), section "Rules inside `core`", rule 7 | Decided on 2026-11-23. |
| The SQL store: Exposed, Flyway, one folder of migrations per dialect | [`infrastructure/sql/README.md`](../../../infrastructure/sql/README.md) | Decided on 2026-11-25: the SQL store uses the Kotlin library Exposed, because Exposed supports SQLite, the engine of the SQL store, and PostgreSQL, which the contributors add only when SQLite shows a problem; Flyway runs the migrations. Decided on 2026-12-02: the SQL store uses `exposed-core` and `exposed-jdbc`, and runs each transaction with the function `transaction` of Exposed, not with `@Transactional` of Spring. Probe of 2026-11-25 (Spring Boot 4.2.0, Exposed 1.6.1, JDK 27, SQLite 3.53, PostgreSQL 18.7): appending 1,000,000 Facts in chunks of 1,000 rows runs at about 0.41 million rows per second on SQLite, against about 1.04 million with `JdbcTemplate.batchUpdate`, and at about 0.13 million rows per second on PostgreSQL with `reWriteBatchedInserts=true`, against about 0.25 million (500,000 Facts); one `batchInsert` call with 1,000,000 Facts ran out of memory at a heap of 1 GB, so [`infrastructure/sql/README.md`](../../../infrastructure/sql/README.md) requires chunks. The memory and the start-up time are in constraint C14 of [`vision.md`](../../project/vision.md). |
| At most one active Indexing Run per Project, with its Run lease | Port `RunRegistry` of [`ports.md`](../ports.md); invariant 4 in [`indexing.md`](../domains/indexing.md), section "Invariants" | Decided. |
| Query path from a Reader to the read ports | [ADR 0003](../../adr/0003-graphql-as-query-contract-with-thin-transport-mounts.md); [ADR 0004](../../adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md) | Decided; the sequence diagram of kickoff item G4 is missing. |
| Tests, coverage and mutation testing: JUnit, Testcontainers, the contract suites of `core-testkit`, JaCoCo and PIT | [`engineering-practices.md`](../../project/engineering-practices.md), section "Testing"; [`modules.md`](../modules.md), section "app and the tests", for the test-scope dependencies on `core-testkit` | Decided. |
| How to write a test: structure, names, test data and its reuse, isolation, style | [`engineering-practices.md`](../../project/engineering-practices.md), section "How to write a test" | Decision (BF, 2026-12-18): the rules T1 to T33. |
| Commit format and git hooks: gitleaks, and ktlint through Spotless | [`engineering-practices.md`](../../project/engineering-practices.md), sections "Commits and pull request titles" and "Git hooks" | Built. |
| Proposed modules without a pom: `indexer/jira` (goal G18), `indexer/sonar` (goal G16), the GitLab archive adapter inside `indexer/gitlab` (goal G15), the test results of a Pipeline Run through `CiSource` (goal G17) | [`modules.md`](../modules.md), section "Proposed modules without a pom" | Proposal: no module has a pom, and no diagram shows the modules. |
| Deployment | Kickoff item G5 | Undecided: the deployment; the trigger of kickoff item G5 is in [`kickoff.md`](../../project/kickoff.md), section "Code before the pitch". |
| Quality goals with numbers | Kickoff item D4 | Undecided: the quality goals with numbers; the trigger of kickoff item D4 is in [`kickoff.md`](../../project/kickoff.md), section "Code before the pitch". |

A contributor adds a row when a new technical topic gets a home, and changes the column "Status on 2026-12-03" (with the new date) when a topic is decided or built.
