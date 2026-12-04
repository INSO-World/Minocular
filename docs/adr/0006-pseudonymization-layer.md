---
status: proposed
---

# Pseudonymization as one read-side layer, switched per mount and per export

Binocular's data names real people: git authors, GitHub users and GitLab users. Demo presenters, analysts, agent users, researchers and teachers need to see Pseudonyms instead ([`stakeholders.md`](../project/stakeholders.md)). `core` therefore provides Pseudonymization as one layer on the read side. The Indexing Run never passes through the Pseudonymization layer, so Pseudonymization cannot break indexing.

## Decision

Proposal: the product team accepts every point below.

### The layer

- **`core` provides the Pseudonymization layer as a read-side decorator.** A decorator is a wrapper with the same interface as the object it wraps. The Pseudonymization layer implements the read ports and calls the real read ports. The `graphql` engine still calls read ports only, so the read path still has no query-service layer ([`use-cases.md`](../architecture/use-cases.md), "Read current state, Mentions and Links").
- **The Pseudonymization layer is the single place that replaces identifying attributes.** Every consumer that shows indexed data must read through the Pseudonymization layer: the `mcp` mount, the `web` mount and the export.
- **The Indexing Run writes through `FactLog` and `RunRegistry`, never through the Pseudonymization layer.** The store keeps the data as the Provider delivered the data.
- **The CLI stays outside the Pseudonymization layer.** The CLI shows the run snapshot and the Run summary, and neither contains an identifying attribute. If the CLI ever shows indexed data, the CLI must read through the Pseudonymization layer.

### The switches

- **Every mount and every export has its own Pseudonymization switch.** `app` reads the switch of the `mcp` mount and of the `web` mount when `serve` starts. The export command reads its own switch when the export command starts.
- **Every Pseudonymization switch is on by default.** The operator turns a switch off explicitly in Binocular's configuration. The default follows "data protection by default" in GDPR Art. 25(2).
- **`app` builds one `graphql` engine per mount.** `app` wires the engine of a mount with the Pseudonymization layer when that mount's switch is on. One `serve` process can therefore show Pseudonyms on `mcp` and real names on `web`.
- **Output is either fully pseudonymized or fully plain.** A mount with the switch off shows real names and no Pseudonyms. A teacher who wants to reveal names compares a pseudonymized mount with a plain mount.
- **The export writes a pseudonymized or a plain portable database file.** The browser opens the static demo's file with no Binocular server. So the export must apply the Pseudonymization layer while writing the file. The export reads the projections and the Facts through the read ports (ADR 0002, amendment "reading Facts"), so the export uses the same Pseudonymization layer as the mounts. A pseudonymized file contains no identifying attribute.

### The Pseudonyms

- **`core` derives each Pseudonym with a keyed hash.** A keyed hash is a hash that only a holder of the key can recompute. The inputs are the Provider instance, the Account's key at that Provider instance and the Pseudonymization key. For a git Account the inputs are the Provider instance `git`, the key of the git Account and the Pseudonymization key (ADR 0002, amendments "Account identity" and "git author without an email"). `core` derives the same Pseudonym from the same inputs whether or not Binocular stores the Pseudonym.
- **The same Account gets the same Pseudonym on every mount and in every export of one installation.** The Pseudonym stays the same after a restart, as long as the Pseudonymization key stays the same.
- **Bots get Pseudonyms like every other Account.** An exception would need a bot mark and its own configuration, and the domain model has no bot mark.
- **One person gets one Pseudonym per Account.** A person with a git Account and a GitHub Account gets two Pseudonyms. Person merging gives one Person one Pseudonym ([`roadmap.md`](../project/roadmap.md)).
- **Undecided: the exact Pseudonym format.** An example is `Author 3f9c`. The format must give two Accounts of one installation two different Pseudonyms. Backlog item B15 in [`story-map.md`](../project/story-map.md) settles the format.

### The Pseudonymization key

- **The operator sets the Pseudonymization key in Binocular's configuration.** Binocular's configuration is `application.yaml` or the environment, where the Readers of ADR 0004 also live.
- **A one-shot CLI command generates a new Pseudonymization key.** Proposal: the command prints the new key, and the operator puts the key into Binocular's configuration. The command name belongs to `driving/cli/README.md`.
- **Binocular fails closed.** `serve` refuses to start when a mount's switch is on and no Pseudonymization key is configured. The export refuses to run under the same condition.
- **Binocular never writes the Pseudonymization key into an export.**
- **A new Pseudonymization key changes every Pseudonym.** Exports written with the old key then no longer match the new Pseudonyms.

### What the Pseudonymization layer guarantees

1. **No identifying attribute leaves a pseudonymized mount or export in a structured field.** The domain model marks which attributes of each entity are identifying attributes. Examples are the name, the email, the login, the provider user id and the avatar of an Account.
2. **A query on a pseudonymized mount cannot filter by a real identifying attribute.** The `graphql` engine of a pseudonymized mount rejects such a filter. The engine accepts Pseudonyms as filter values.
3. **Free text is best effort.** The Pseudonymization layer replaces text that points at a known Account. Examples are a `Signed-off-by` trailer, a `Co-authored-by` trailer and an `@mention`. An Account is known when any Project in the store contains the Account. The Pseudonymization layer shows other text as written, including names in branch names and in commit messages.

### What the Pseudonymization layer does not guarantee

- **Pseudonymization is not anonymization.** Pseudonymized output stays personal data under GDPR (Art. 4(5), Recital 26).
- **Pseudonymization does not stop deliberate re-identification.** Commit hashes, timestamps, unmatched free text and the public repositories still point at the person.
- **Binocular never presents a pseudonymized export as cleared for publication.** The operator decides whether to publish an export.

### Undecided

- **Undecided: whether Facts keep identifying attributes or refer to Accounts by key, and whether Binocular stores each Pseudonym next to its Account.** The product team settles both storage questions in an internal discussion (backlog item B13). The Pseudonymization layer works with every answer.
- **Undecided: erasure of a data subject's identifying attributes.** Data protection settles erasure (backlog item B14).

## Considered options

- **A per-request option on the query contract.** Rejected: an agent could turn the option off in its own request.
- **Pseudonymization per Reader or per Project.** Rejected: a misconfigured Reader rule would leak identifying attributes to an LLM provider.
- **Numbered Pseudonyms, such as "Author 17".** Rejected: the numbers depend on the order of indexing, so `core` cannot derive the number from the Account and the Pseudonymization key.
- **Pseudonyms as an unkeyed hash of the email.** Rejected: anyone can hash candidate emails and match them to a Pseudonym.
- **A Pseudonym next to the real name on a plain mount.** Rejected: output is either fully pseudonymized or fully plain.
- **Readable names for bots.** Rejected: an exception needs a bot mark and its own configuration.
- **True anonymization.** Rejected: commit hashes and the public repositories make anonymization impossible while keeping the data useful.
- **Honouring `.mailmap`.** Deferred with Person merging, because `.mailmap` merges git Accounts.

## Consequences

- An agent on a pseudonymized `mcp` mount cannot answer questions about a person by real name.
- The query contract needs filters that take a Pseudonym as a value.
- The contract tests must prove one property (backlog item B10). The Indexing Run stores the same Facts with every Pseudonymization switch on or off.
- Every new consumer of indexed data must read through the Pseudonymization layer.
- `app` gains two non-wiring responsibilities beyond the Reader authentication and the Project and Source configuration of the ADR 0001 amendment: `app` reads the Pseudonymization switches and the Pseudonymization key, and `app` refuses to start `serve` or the export when a switch is on and no Pseudonymization key is configured. `app` also gains two commands: the export and the generation of a Pseudonymization key.

## Amendment (2026-11-20, unmapped Provider attributes)

- **Every Provider attribute that no Attribute mapping maps to a Canonical attribute counts as an Identifying attribute.** Binocular stores every Provider attribute ([ADR 0002](./0002-append-only-facts-with-core-projections.md), amendment "shape of a Fact"), and the domain model can mark only the Canonical attributes. Example: a Jira custom field "Reviewer" that holds a Jira user never appears on a mount or in an export while the Pseudonymization switch of the mount or the export is on. Rejected: treating an unmapped Provider attribute as not identifying, because a custom field of one Jira instance may hold a person.
