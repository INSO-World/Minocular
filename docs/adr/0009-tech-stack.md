---
status: accepted
---

# Tech stack: Kotlin on JDK 25, Spring Boot outside `core`, Maven

The backend has one language, one Java version, one application framework and one build tool. Before this ADR, only the research file [`technology-compatibility.md`](../research/technology-compatibility.md) of 2026-11-07 recorded the four choices, and the parent [`pom.xml`](../../pom.xml) implemented the four choices (item D3 of [`kickoff.md`](../project/kickoff.md)). A change of one of the four choices changes every module, so the tech stack is the most expensive decision of the backend.

Status `accepted` since 2026-12-02: the Product Owner accepted this ADR before the pitch. Question 3 of the pitch, "Can every contributor work in Kotlin on the JVM?" ([`kickoff.md`](../project/kickoff.md), Phase 3), collects feedback on the decision, and a `feedback` issue of Phase 4 changes this ADR only through an amendment of this ADR.

## Decision

Decision (Product Owner, 2026-12-02): the decisions 1 to 5 below. The diagram in [`implementation/README.md`](../architecture/implementation/README.md), section "Tech stack", shows the layers of the backend and the technology of each layer.

1. **Every module is written in Kotlin.** `core`, `core-testkit`, every adapter module and `app` hold Kotlin source and no Java source. The property `kotlin.version` of the parent `pom.xml` sets the Kotlin version of every module.
   - The decisions about `core` rely on checks of the Kotlin compiler. [ADR 0007](./0007-error-model.md) relies on a `sealed interface` and an exhaustive `when`. [ADR 0008](./0008-entity-classes-and-the-iid.md) makes a key with one field an inline value class (decision 3), and makes a property `null` while no Fact states the value of the property (decision 2). The Kotlin compiler rejects a read of a nullable property without a check for `null`.
   - The SQL store uses Exposed, a Kotlin library ([`implementation/README.md`](../architecture/implementation/README.md), row "The SQL store").
   - The code of the Kotlin attempt that may move into this repository is Kotlin ([`vision.md`](../project/vision.md), constraint C15).
   - Goal G12 of [`vision.md`](../project/vision.md) lets contributors add a metric as an extension written in Kotlin on the JVM.
   - Exception: the native part of `indexer/git/gix`. gitoxide is a library written in Rust, and UniFFI generates the Kotlin binding of gitoxide ([`indexer/git/gix/README.md`](../../indexer/git/gix/README.md); [`roadmap.md`](../project/roadmap.md), section "Settled by the review meeting of 2026-11-24"). Decision (Product Owner, 2026-12-02): the Rust code of the binding lives in this repository, only in the module `indexer/git/gix`. Undecided: how the Maven build gets the native library of gitoxide for each operating system; the first issue that adds code to `indexer/git/gix` settles the question.
2. **JDK 25 is the Java version of the build and of the runtime.** The property `java.version` of the parent `pom.xml` is `25`, so the compilers write class files for Java 25. The Maven Enforcer rule `enforce-environment` in the parent `pom.xml` fails the build on a JDK below 25. JDK 25 is the newest JDK with long-term support on 2026-12-02. Spring Framework 7 recommends JDK 25 ([`technology-compatibility.md`](../research/technology-compatibility.md), section 0).
3. **Spring Boot runs in the adapter modules and in `app`, never in `core`.** [ADR 0001](./0001-hexagonal-architecture-single-core.md) owns the rule that `core` uses no framework, and the Maven Enforcer rule `enforce-core-purity` in `core/pom.xml` enforces the rule. `app` is the only Spring Boot application ([ADR 0001](./0001-hexagonal-architecture-single-core.md), amendment of 2026-11-10, "One composition root"). The parent `pom.xml` inherits `spring-boot-starter-parent`. For every module, the Spring Boot BOM therefore manages the versions of Spring, of the libraries in the BOM and of the Maven plugins in the BOM.
   - Decisions of other docs use Spring: `app` hosts the OAuth 2.1 authorization server of Spring ([ADR 0004](./0004-oauth2-1-jwt-and-readers-for-the-query-surface.md)), and each module binds its settings with a config class of Spring Boot ([`implementation/README.md`](../architecture/implementation/README.md), section "Configuration properties").
   - No class of Binocular relies on a proxy of Spring. Every `@Configuration` class sets `proxyBeanMethods = false`. A `@Bean` method receives its dependencies as parameters and calls no other `@Bean` method. Binocular uses neither `@Async` nor `@Transactional` of Spring, and no Kotlin compiler plugin `spring`. A module that needs a Spring feature that works only through a proxy amends this ADR first. Example:

     ```kotlin
     @Configuration(proxyBeanMethods = false)
     class IndexingWiring {
         @Bean
         fun factLog(database: Database): FactLog = SqlFactLog(database)

         @Bean
         fun startIndexingRun(factLog: FactLog, clock: Clock, executor: Executor): StartIndexingRun =
             StartIndexingRunUseCase(factLog, clock, executor) // factLog is a parameter, not a call of factLog()
     }
     ```
4. **Maven is the build tool.** One Maven reactor builds every module, and the parent `pom.xml` holds every version ([`implementation/README.md`](../architecture/implementation/README.md), section "Top-level shape"). The Maven Wrapper `./mvnw` pins the Maven version that CI uses. The rule `enforce-environment` fails the build on a Maven version below 3.9.0.
   - [ADR 0001](./0001-hexagonal-architecture-single-core.md) enforces the module boundaries through the Maven dependencies and the Maven Enforcer rules. The research of 2026-11-07 tested the rule `bannedDependencies` of Maven Enforcer: the rule failed the build of a `core` with a direct Spring dependency, and failed the build of a `core` with a transitive Spring dependency ([`technology-compatibility.md`](../research/technology-compatibility.md), section 8).
5. **Asynchronous work runs in Kotlin coroutines.**
   - `core` may depend on the library `kotlinx-coroutines-core` at compile scope. The library uses no framework, and the Maven Enforcer rule `enforce-core-purity` in `core/pom.xml` allows the library ([`core/README.md`](../../core/README.md), section "How it fits in"). The Spring Boot BOM manages the version of the library.
   - `core` runs the parts of an Indexing Run in coroutines: the parallel parts, the cancellation and the progress. The coroutines run on a dispatcher that `core` makes from the `java.util.concurrent.Executor` that `app` passes to the constructor of the `UseCase` class ([ADR 0007](./0007-error-model.md), amendment of 2026-11-30), for example with `executor.asCoroutineDispatcher()`. `app` may pass an `Executor` of virtual threads.
   - The ports of `core` are blocking: no port declares a `suspend` function (rule 9 of [`core/README.md`](../../core/README.md), section "Rules inside `core`"). JDBC through Exposed blocks, and gitoxide through UniFFI blocks. One appended batch is the transactional unit ([`domain-model.md`](../architecture/domain-model.md), section "Consistency boundaries"), so a cancelled Indexing Run stops between two batches and loses no part of a batch. `core` waits for a throttled Provider with the function `delay`, and a cancellation stops the wait at once ([ADR 0007](./0007-error-model.md), row 2). During the wait, `core` renews the Run lease ([`indexing.md`](../architecture/domains/indexing.md), section "Reaction to a Call outcome"). A single `delay` until the end of the throttle does not renew the Run lease: the wait can last up to 15 minutes, and the Run lease that [`CONTEXT.md`](../../CONTEXT.md) proposes ends 2 minutes after its last renewal.

## Considered options

- **Rejected: TypeScript on Node.js, the stack of the old backend** ([`vision.md`](../project/vision.md), problem P2). The code of the Kotlin attempt that may move into this repository (constraint C15), the library Exposed of the SQL store and the metric extensions of goal G12 are Kotlin on the JVM. The old backend writes its data to ArangoDB, and ArangoDB is deprecated and read-only ([`roadmap.md`](../project/roadmap.md), section "Settled by the review meeting of 2026-11-24").
- **Rejected: Java.** Java 25 has sealed interfaces and an exhaustive `switch`, so [ADR 0007](./0007-error-model.md) works in Java. Java 25 has no inline value class for the keys of [ADR 0008](./0008-entity-classes-and-the-iid.md), decision 3, and the Java compiler does not check a read of a value that can be `null`. Java code cannot call a Kotlin function with a parameter of an inline value class by the plain name of the function ([ADR 0008](./0008-entity-classes-and-the-iid.md), section "Consequences"). Java has one advantage: a contributor who knows Java and does not know Kotlin starts without a new language. Question 3 of the pitch checks whether the advantage matters to the team.
- **Rejected: Gradle.** A Gradle build compiles only the changed parts and keeps a build cache, so a Gradle build can take less time than a Maven build. The arguments against Gradle:
  - [ADR 0001](./0001-hexagonal-architecture-single-core.md) names the Maven module dependencies as the primary mechanism that enforces the module boundaries.
  - The research of 2026-11-07 tested the Maven Enforcer rules (section 8) and the Kotlin build under `spring-boot-starter-parent` (section 9). The research tested no Gradle build.
  - A build file of Gradle is a program in Kotlin or Groovy. A `pom.xml` declares the build and holds no program.
  - The CI workflows, the PIT job, the gitleaks profile and the git hooks run through Maven ([`engineering-practices.md`](../project/engineering-practices.md)).
- **Rejected: `@Async` of Spring.** `core` cannot use `@Async`, because the rule `enforce-core-purity` bans Spring in `core`. `@Async` works only through a proxy: an `@Async` method that is `final`, or that its own class calls, runs synchronously without an error. `@Async` cancels no group of tasks together.
- **Rejected: `suspend` ports.** A `suspend` function can be called only from a coroutine, so the keyword changes every adapter and every contract suite. The adapters of JDBC and gitoxide block, so a `suspend` port wraps a blocking call and cancels no earlier than a blocking port.
- **Rejected: the structured concurrency of Java (`StructuredTaskScope`).** The API is a preview feature in JDK 25.
- **Rejected: the Kotlin compiler plugin `spring`.** The plugin opens the classes with a Spring annotation for the proxies of Spring. No class of Binocular relies on a proxy of Spring (decision 3), so no class needs the plugin.
- **Deferred: a Kotlin Multiplatform `core`.** [ADR 0001](./0001-hexagonal-architecture-single-core.md), section "Considered options", owns the option.

## Consequences

- Every contributor needs JDK 25 or later and writes Kotlin. The rule `enforce-environment` fails the build on a JDK below 25.
- The property `kotlin.version` can name a Kotlin version that is newer than the Kotlin version that Spring Boot tests. While a gap exists, a comment beside the property in the parent `pom.xml` names the gap, and the contributor who closes the gap removes the comment. `mvn verify` in CI is the only check of the combination ([`technology-compatibility.md`](../research/technology-compatibility.md), section "UNVERIFIED list", item 1).
- The Kotlin compiler makes every class `final`, except a class that the source marks `open`. No class of Binocular relies on a proxy of Spring (decision 3), so no class needs `open`. A `@Configuration` class without `proxyBeanMethods = false` stops the start of `app` with an error, because Spring cannot subclass a `final` class. The SQL store runs each transaction with the function `transaction` of Exposed ([`infrastructure/sql/README.md`](../../infrastructure/sql/README.md)).
- PIT reports mutants in code that the Kotlin compiler generates, for example in null checks and in the methods of a `data class`. The Arcmutate plugin that filters the mutants in generated code is commercial, and the build uses no Arcmutate plugin ([`technology-compatibility.md`](../research/technology-compatibility.md), section 8). [`engineering-practices.md`](../project/engineering-practices.md), section "Testing", owns the mutation threshold.
- The driver `sqlite-jdbc` loads native code. On JDK 25 the JVM prints a warning about native access, unless the manifest of the jar of `app` holds `Enable-Native-Access: ALL-UNNAMED` or the command line holds `--enable-native-access=ALL-UNNAMED` ([`technology-compatibility.md`](../research/technology-compatibility.md), section 2). Undecided: which of the two options `app` uses; item G5 of [`kickoff.md`](../project/kickoff.md), the deployment, settles the question.
- In the Local profile, the IntelliJ plugin starts the backend as a separate process. The separate process needs a Java runtime of JDK 25 or later on the machine of the developer ([`vision.md`](../project/vision.md), constraint C14).
- [ADR 0010](./0010-graphql-engine-and-cli-parser.md) records the library choices inside this tech stack: graphql-java for `driving/legacy` and `driving/graphql`, and picocli for `driving/cli`.
- A change of the language, of the framework or of the build tool needs a new ADR that supersedes this ADR. A move to a newer JDK changes the property `java.version`, the rule `enforce-environment` and decision 2 of this ADR in one pull request.
