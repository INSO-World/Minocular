# indexer/gitlab

`indexer/gitlab` reads Issues, Change Requests, Notes and Pipeline Runs from GitLab and maps them to Facts.

## Responsible for

- The ITS data that GitLab holds, such as Issues, Change Requests and Notes. The module implements the port `ItsSource` ([`its.md`](../../docs/architecture/domains/its.md)).
- The CI data that GitLab holds: the Pipeline Runs. The module implements the port `CiSource` ([`ci.md`](../../docs/architecture/domains/ci.md)).
- The syntax of a Mention in GitLab text: `#n` for an Issue and `!n` for a Change Request. The module implements the port `MentionFinder` ([`links.md`](../../docs/architecture/domains/links.md), section "Mention").
- The GitLab client and the authentication. The client and the authentication live in `indexer/gitlab` ([`modules.md`](../../docs/architecture/modules.md), decision "One module per Provider").
- Proposal (goal G15): the GitLab archive adapter. See the next section.

## Not responsible for

- Pagination, rate limits and retries belong to [`indexer/http`](../http/).
- Code that GitHub also needs. A shared piece of code belongs in `indexer/http`, and `indexer/gitlab` never depends on `indexer/github`.
- Rules of the domain, such as how a Mention becomes a Link, belong to [`core`](../../core/).
- Git history. The module [`indexer/git/gix`](../git/gix/) reads git repositories.

## How it fits in

- `core` calls the ports `ItsSource`, `CiSource` and `MentionFinder`, and `indexer/gitlab` implements them ([`ports.md`](../../docs/architecture/ports.md)).
- `indexer/gitlab` depends only on `core` and on `indexer/http`. The Maven Enforcer rule `enforce-layer-rules` in `indexer/pom.xml` enforces the dependencies.
- In test scope, `indexer/gitlab` uses `core-testkit`.

```mermaid
flowchart LR
    gitlab["indexer/gitlab"]
    core["core"]
    http["indexer/http"]
    testkit["core-testkit"]
    gitlab -->|"implements ItsSource, CiSource, MentionFinder"| core
    gitlab --> http
    gitlab -.->|test scope| testkit
```

## Where the code goes

Code that maps a GitLab type to a type of `core` goes in the package `at.ac.inso.busy.binocular.indexer.gitlab.mapping` ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Package names").

Goes in `indexer/gitlab`:

- A new GitLab field that maps to an attribute of a Change Request.
- The Mention syntax `!n`.
- The login with the GitLab access token.
- A configuration property that only `indexer/gitlab` uses, with its config class and its metadata entry ([`implementation/README.md`](../../docs/architecture/implementation/README.md), section "Configuration properties").

Does not go in `indexer/gitlab`:

- Paging code for HTTP APIs belongs in `indexer/http`.
- The rule that turns a Mention into a Link belongs in `core`, domain area `links`.
- Code for GitHub belongs in `indexer/github`.

[`CONTEXT.md`](./CONTEXT.md) maps each GitLab word to a glossary term. For example, a GitLab merge request is a Change Request. [`where-does-my-change-go.md`](../../docs/architecture/where-does-my-change-go.md) lists more examples.

## The GitLab archive adapter lives in this module

Proposal ([`vision.md`](../../docs/project/vision.md), goal G15, release v1.2 of
[`roadmap.md`](../../docs/project/roadmap.md)): the archive adapter is part of the module
`indexer/gitlab`, not a sibling module in `indexer/`. Proposal: the archive adapter maps the JSON objects of a
GitLab archive to the data model. Two reasons decide the place:

1. A GitLab archive must yield the same Facts as the GitLab indexer yields for the same
   items. The archive adapter therefore reuses the mapping from GitLab objects to Facts that
   this module already holds. A sibling module would need that mapping, and indexer
   siblings must not depend on each other ([`modules.md`](../../docs/architecture/modules.md)).
2. The Provider of a GitLab archive is GitLab, and `indexer/` has one module per Provider
   ([`modules.md`](../../docs/architecture/modules.md)).

The archive adapter reads files, not the GitLab API, so it does not use `indexer/http`.
The archive adapter does not read the git bundle of the GitLab archive. The git indexer
reads the git bundle like every git repository (goal G15).

Undecided: the GitLab archive formats that the archive adapter reads; the deferred decision
"GitLab archive formats" in [`roadmap.md`](../../docs/project/roadmap.md) settles the
formats before v1.2.

## Build and test

`mvn -pl indexer/gitlab test` runs the tests. The module passes the contract suites of `ItsSource`, `CiSource` and `MentionFinder` from [`core-testkit`](../../core-testkit/). A few tests use the live GitLab client. They run only with a profile.

A behaviour that only GitLab has gets a separate test in `indexer/gitlab`, for example the rule that a retried job gets a new id. The test names the special case and the reason that the shared suite cannot cover the case ([`engineering-practices.md`](../../docs/project/engineering-practices.md), section "Testing"). No separate test exists yet.

## Read next

- [`facts-by-example.md`](./docs/facts-by-example.md): one Issue from the answers of GitLab to the Facts in the store.
- [`its.md`](../../docs/architecture/domains/its.md): the Issues, Change Requests, Notes, Milestones, Sprints and Labels that an ITS Source states.
- [`ci.md`](../../docs/architecture/domains/ci.md): the Pipeline Runs, Pipeline Jobs and test results that a CI Source states.
- [`links.md`](../../docs/architecture/domains/links.md): the Mentions that `MentionFinder` finds.
- [`compatibility.md`](../../docs/architecture/domains/compatibility.md): Proposal (goal G15): the GitLab archive.
- [`ports.md`](../../docs/architecture/ports.md): the rows `ItsSource`, `CiSource` and `MentionFinder`.
