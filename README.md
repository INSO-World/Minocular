# Binocular

Binocular copies software-engineering data from external systems into one store. Binocular reads version control, issue tracking and continuous integration (CI). Binocular serves the data, and the values that Binocular derives from the data, read-only ([`vision.md`](./docs/project/vision.md)).

Binocular links the data across Providers such as git, GitHub and GitLab. For example, Binocular links a Commit to the Issue that the message of the Commit names. Programs such as `binocular-frontend-new` show the data. Binocular does not show the data.

Why Binocular replaces the old backend: see the section ["Why a new backend"](./docs/project/vision.md#why-a-new-backend) of `vision.md`.

Status: Binocular is under construction. The [roadmap](./docs/project/roadmap.md) shows what is planned and what is done.

## Start here

- **Understand the system (35 minutes):** read [`docs/README.md`](./docs/README.md).
- **Start contributing:** read [`CONTRIBUTING.md`](./CONTRIBUTING.md).
- **Follow the decisions:** read the section ["Follow the decisions"](./docs/README.md#follow-the-decisions) of `docs/README.md`.

## Build

`./mvnw verify` is the one local gate. The command runs the tests, the architecture rules and the format check. The build needs Java 25.

## Configure

The Operator declares each Project and its Sources in YAML. `./binocular index --full` then reads the Sources into the store, and `./binocular serve` answers queries. The example and the rules for every key, including the token environment variables, live in the section ["Configuration properties"](./docs/architecture/implementation/README.md#configuration-properties) of `docs/architecture/implementation/README.md`.

## Licence

MIT. See the section ["Licence"](./CONTRIBUTING.md#licence) of `CONTRIBUTING.md`.
