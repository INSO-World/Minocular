# System context

Granularity: Binocular as one box, with the people and systems around it, in three small diagrams that share their node names. Diagram 1 shows which consumer each user opens, diagram 2 shows which entry point of Binocular each consumer calls, and diagram 3 shows what Binocular reads and writes. The users are in [`stakeholders.md`](../project/stakeholders.md), their use cases in [use-cases.md](./use-cases.md), the modules in [modules.md](./modules.md) and the run behaviour in [indexing-run.md](./indexing-run.md). An Agent user is any user of diagram 1 who works through an agent host.

## 1. Users and the consumers they open

```mermaid
flowchart LR
    tutor["Tutor"]
    se["Software engineer"]
    tl["Technical lead"]
    pm["Project manager"]
    res["Researcher"]
    demoP["Demo presenter"]

    fe["binocular-frontend-new"]
    ide["IntelliJ plugin, from v2.1"]
    agent["Agent host, from v2.0"]
    webapp["New web application, Proposal"]
    demo["Demo page"]

    tutor --> fe
    demoP --> fe
    demoP --> demo
    se --> ide
    se --> agent
    tl --> ide
    tl --> agent
    tl --> webapp
    pm --> webapp
    pm --> agent
    res --> agent
```

The Researcher also reads the Legacy export and the store directly (diagram 2 and diagram 3).

## 2. Consumers and the entry points of Binocular

```mermaid
flowchart LR
    fe["binocular-frontend-new"]
    ide["IntelliJ plugin, from v2.1"]
    agent["Agent host, from v2.0"]
    webapp["New web application, Proposal"]
    demo["Demo page"]
    res["Researcher"]

    subgraph binocular["Binocular"]
        legacy["Legacy mount: frozen schema at /graphQl, no authentication, 127.0.0.1 by default"]
        export[("Legacy export, from v1.1")]
        mcp["mcp mount: designed query contract, OAuth, Pseudonyms by default"]
        web["web mount: designed query contract"]
        cmd["Command endpoint: start an Indexing Run"]
    end

    fe --> legacy
    export --> demo
    res --> export
    agent --> mcp
    webapp --> web
    ide -->|"web or mcp mount, Undecided"| web
    ide --> cmd
    webapp --> cmd
```

A consumer follows the progress of a run it started by polling the run snapshot through its mount; Binocular pushes nothing (non-goal N9).

Binocular runs in one of two Deployment profiles (constraint C7 of [`vision.md`](../project/vision.md)). In the Server profile, an Operator runs one installation for an organisation. From v2.0, every Reader of the `mcp` mount or the `web` mount logs in through OAuth ([ADR 0004](../adr/0004-oauth2-1-jwt-and-readers-for-the-query-surface.md)). The Legacy mount serves without authentication, and an Operator who sets a bind address other than `127.0.0.1` puts a login in front of the Legacy mount (constraint C5 of [`vision.md`](../project/vision.md)). In the Local profile, the IntelliJ plugin or an agent host starts the backend as a process on the machine of one user, and the backend listens only on a loopback address. The IntelliJ plugin starts one backend process per Project. Undecided: how the backend authenticates a caller in the Local profile (constraint C7). Both profiles offer every entry point of the diagram above.

## 3. What Binocular reads and writes

```mermaid
flowchart LR
    sched["External scheduler, optional"]
    res["Researcher"]

    subgraph binocular["Binocular"]
        cli["CLI: start, cancel and follow Indexing Runs"]
        core["core: Facts, projections, derived values"]
    end

    git["git repositories"]
    github["GitHub: issues, pull requests, Actions"]
    gitlab["GitLab: issues, merge requests, pipelines, time logs"]
    archive["GitLab archive, from v1.2"]
    jira["Jira: issues, worklogs, sprints, Proposal"]
    sonar["Sonar: quality gate, Proposal"]
    store[("Store: SQLite, PostgreSQL when SQLite shows a problem")]

    sched --> cli
    cli --> core
    core -->|reads| git
    core -->|reads| github
    core -->|reads| gitlab
    core -->|reads| archive
    core -->|reads| jira
    core -->|reads| sonar
    core -->|writes and reads| store
    res -.->|"plain SQL, no compatibility promise"| store
```
