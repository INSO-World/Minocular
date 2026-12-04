# binocular-app
@README.md

## Docs

The code of this module must agree with the README of this module and with the docs below. A disagreement is a major bug, handled as the root [`AGENTS.md`](../AGENTS.md) says under "The code agrees with the docs".

- [`modules.md`](../docs/architecture/modules.md): the decision "One composition root" and the section "app and the tests": what `app` wires. The README of this module names what `app` hosts.
- [`project.md`](../docs/architecture/domains/project.md): the Project and Source configuration that `app` loads as the port `ProjectCatalog`.
- [`access.md`](../docs/architecture/domains/access.md): the Reader authentication that `app` hosts.
- [`pseudonymization.md`](../docs/architecture/domains/pseudonymization.md): Proposal: the Pseudonymization switches and the Pseudonymization key that `app` reads.
- [`implementation/README.md`](../docs/architecture/implementation/README.md): row "Configuration properties and profiles".
- [`implementation/README.md`](../docs/architecture/implementation/README.md), section "Configuration properties": read it before you add, rename, remove or read a setting. It names the config class, the metadata file and the one path of a setting into the code.

## Vocabulary

Its `CONTEXT.md` records the runtime-configuration vocabulary (command, profile) but no
domain terms.
