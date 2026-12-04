# indexer/github

`indexer/github` reads Issues, Change Requests, Notes and Pipeline Runs from GitHub and maps them to Facts.

## Responsible for

- The ITS data that GitHub holds, such as Issues, Change Requests, Notes, Milestones and Labels. The module implements the port `ItsSource` ([`its.md`](../../docs/architecture/domains/its.md)).
- The CI data that GitHub holds: the Pipeline Runs. Proposal (goal G17): the test results of each Pipeline Run. The module implements the port `CiSource` ([`ci.md`](../../docs/architecture/domains/ci.md)).
- The syntax of a Mention in GitHub text, such as `#12`. The module implements the port `MentionFinder` ([`links.md`](../../docs/architecture/domains/links.md), section "Mention").
- The GitHub client and the authentication. The client and the authentication live in `indexer/github` ([`modules.md`](../../docs/architecture/modules.md), decision "One module per Provider").

## Not responsible for

- Pagination, rate limits and retries belong to [`indexer/http`](../http/).
- Code that GitLab also needs. A shared piece of code belongs in `indexer/http`, and `indexer/github` never depends on `indexer/gitlab`.
- Rules of the domain, such as how a Mention becomes a Link, belong to [`core`](../../core/).
- GitHub Projects, the boards. They map to nothing, on purpose ([`CONTEXT.md`](./CONTEXT.md)).
- Git history. The module [`indexer/git/gix`](../git/gix/) reads git repositories.

## How it fits in

- `core` calls the ports `ItsSource`, `CiSource` and `MentionFinder`, and `indexer/github` implements them ([`ports.md`](../../docs/architecture/ports.md)).
- `indexer/github` depends only on `core` and on `indexer/http`. The Maven Enforcer rule `enforce-layer-rules` in `indexer/pom.xml` enforces the dependencies.
- In test scope, `indexer/github` uses `core-testkit`.

```mermaid
flowchart LR
    github["indexer/github"]
    core["core"]
    http["indexer/http"]
    testkit["core-testkit"]
    github -->|"implements ItsSource, CiSource, MentionFinder"| core
    github --> http
    github -.->|test scope| testkit
```

## Where the code goes

Code that maps a GitHub type to a type of `core` goes in the package `at.ac.inso.busy.binocular.indexer.github.mapping` ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Package names").

Goes in `indexer/github`:

- A new GitHub field that maps to an attribute of a Change Request.
- The Mention syntax `#12`.
- The login with the GitHub access token.
- A configuration property that only `indexer/github` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `indexer/github`:

- Paging code for HTTP APIs belongs in `indexer/http`.
- The rule that turns a Mention into a Link belongs in `core`, domain area `links`.
- Code for GitLab belongs in `indexer/gitlab`.

[`CONTEXT.md`](./CONTEXT.md) maps each GitHub word to a glossary term. For example, a GitHub pull request is a Change Request. [`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples.

## Build and test

`mvn -pl indexer/github test` runs the tests. The module passes the contract suites of `ItsSource`, `CiSource` and `MentionFinder` from [`core-testkit`](../../core-testkit/). A few tests use the live GitHub client. They run only with a profile, and the default build uses no live network.

A behaviour that only GitHub has gets a separate test in `indexer/github`. The test names the special case and the reason that the shared suite cannot cover the case ([`engineering-practices.md`](../../docs/project/engineering-practices.md), section "Testing"). No separate test exists yet.

## Read next

- [`facts-by-example.md`](./docs/facts-by-example.md): one Issue from the answers of GitHub to the Facts in the store.
- [`its.md`](../../docs/architecture/domains/its.md): the Issues, Change Requests, Notes, Milestones, Sprints and Labels that an ITS Source states.
- [`ci.md`](../../docs/architecture/domains/ci.md): the Pipeline Runs, Pipeline Jobs and test results that a CI Source states.
- [`links.md`](../../docs/architecture/domains/links.md): the Mentions that `MentionFinder` finds.
- [`ports.md`](../../docs/architecture/ports.md): the rows `ItsSource`, `CiSource` and `MentionFinder`.
- [`CONTEXT.md`](./CONTEXT.md): the GitHub words and their glossary terms.
