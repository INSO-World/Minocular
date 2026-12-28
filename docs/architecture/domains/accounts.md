# Accounts

> Domain area `accounts` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), Account, Author matching strategy. Ports ([`ports.md`](../ports.md)): none of its own; the Accounts arrive through `VcsSource`, `ItsSource` and `CiSource`. The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

The domain area `accounts` describes who acted: the Accounts of a Project and how `core` matches the authors of Commits to Accounts. The research behind the git Accounts is [`git-account-scope.md`](../../research/git-account-scope.md).

## Accounts and the attributes that point at a person

Decision (Product Owner, 2026-11-20): an ITS Source and a CI Source state their Accounts, and `core` links them; for git, the Commit keeps the author as written, and `core` derives the git Account.

1. An ITS Source and a CI Source (and a QA Source, goal G16 of [`vision.md`](../../project/vision.md)) have an account domain: the Provider names each user by its own id. Every field of an item that names a user, such as the author, the assignee or the user of a time log, becomes a Link to an Account, and only the Account holds the Identifying attributes of the user: the name, the login, the email, the avatar and the Provider's user id. Example: the GitLab Note `9001` has the Link "authored by" to the Account (`gitlab.example.org`, user id `42`), and the Note holds no name.
2. git enforces no identity: an author writes any name and any email into a Commit. A Commit therefore holds the parts of the author and of the committer as git states them, each as a property of its own: the name, the email, and the time with its UTC offset, such as `2026-11-20T10:00:00+01:00`, and `core` derives the Link "authored by" from the Commit to a git Account by the Author matching strategy. The git Account is a projection, and `core` rebuilds every git Account when the Author matching strategy changes.
3. The first Author matching strategy links a Commit to the git Account whose key is the lower-cased author email ([ADR 0002](../../adr/0002-append-only-facts-with-core-projections.md), amendment "Account identity"). An author without an email, such as `Alice <>`, has the lower-cased key `alice <>`, and an author without a name and an email has the key `<>` (ADR 0002, amendment "git author without an email"). Example: the Commit `abc123` holds `Alice <Alice@Example.org>` and the Commit `def456` holds `alice <alice@example.org>`; both Commits have the Link "authored by" to the git Account `alice@example.org`, and the Legacy mount composes the two `gitSignature` values `Alice <Alice@Example.org>` and `alice <alice@example.org>` from the two Commits (constraint C12 of `vision.md`).

Decision (Product Owner, 2026-11-20): the name stays one string, as git states the name. `core` stores no first name and no last name, because a split is a guess that fails for names such as `José María García López`, `Ng`, `李小龙` and `van der Berg`, and no use case of [`data-needs.md`](../data-needs.md) reads a first name or a last name. The local part and the domain of an email, `alice` and `example.org`, are computed on read. The Commit keeps the spelling as written, such as `Alice@Example.org`, because the Legacy mount composes the `gitSignature` of the old backend from the spelling.

Decision (Product Owner, 2026-11-20): an Indexing Run removes the whitespace at the start and at the end of every name, email, login and key, and keeps every title, body and commit message as the Provider returns it, because the leading whitespace of a body can carry meaning, for example four spaces that open a code block in Markdown.

Undecided: whether the Pseudonym of a git Account stays the same when a later Author matching strategy links the Account to another key; [ADR 0006](../../adr/0006-pseudonymization-layer.md) derives the Pseudonym from the key of the Account.

## Web URL of an Account

Proposal (LEG-2, [ADR 0011](../../adr/0011-canonical-attribute-names-for-the-missing-fields.md)): an Account gets the Canonical attribute `web URL`, the link to the profile of the Account on its Provider instance, with the value type `Text` ([ADR 0011](../../adr/0011-canonical-attribute-names-for-the-missing-fields.md), rule 5; [`recording.md`](recording.md), section "Encoding a value for its digest"). A git Account has no `web URL`, because git states no profile page. GitHub states the user's own `html_url`, and GitLab states the user's own `web_url`. This section is UNVERIFIED until the contributors of `core`, `gix`, GitHub and GitLab approve the name.

Not included (LEG-2): reading the `web URL` of an Account from a Provider, and the mapping to the old GraphQL fields of the Legacy mount.

## Deviations from the Legacy backend

Decision (Product Owner, 2026-12-02): the rows below are the accepted differences between the Legacy mount and the old backend for the people of a Project, on the GitHub data of the parity image ([`vision.md`](../../project/vision.md), constraint C4). The parity harness reads them from a file in `driving/legacy/src/test/resources`. [`old-backend.md`](../../research/old-backend.md) holds the evidence, with section numbers, for every row. The ids of a `User` and an `Account` are opaque ArangoDB `_key` values in the old backend and the entity's own key in the new model, so the parity test compares them by consistency, not by value ([`vcs.md`](vcs.md), section "Deviations from the Legacy backend"; [`old-backend.md`](../../research/old-backend.md), §5.1).

| Field | The accepted difference | Evidence |
|---|---|---|
| `account.user` and `user.account` | The old value is the git user, or the account, whose name matches best, found by the matcher `findBestUserMatchLeve`; the two directions are not inverses of each other. `driving/legacy` runs the matcher independently from each side with the rule of the old backend. The data model stays without Person merging (non-goal N5). | [`old-backend.md`](../../research/old-backend.md), §5.2 |
| `login`, `name` and `url` of a GitHub user who is not an assignable user of the repository | The old answer keeps a real, distinct `login`, `url` and `id` for each such user and sets only `name` to `null`; no such user is collapsed into one account. The Legacy mount answers the identical way: a null `name` on a distinct Account. (Corrects the earlier claim that such users share one collapsed account.) | [`old-backend.md`](../../research/old-backend.md), §5 claim 11 |

Out of the parity scope, proven instead by the provider contract suite (decision of 2026-12-02, constraint C4: the parity image holds no GitLab account). The old-backend behaviour stays recorded in [`old-backend.md`](../../research/old-backend.md), §5 claim 6: the `platform` of a GitLab account is wrongly `GitHub`.
