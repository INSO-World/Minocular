# CONTEXT — binocular-indexer-git

The git technology → domain mapping of the git indexer `gix`. The Glossary
([`../../CONTEXT.md`](../../CONTEXT.md)) owns the canonical term; this file maps git's
wording onto it.

| git term | glossary term |
|---|---|
| branch / tag | Ref |
| the set of refs a Project tracks | Ref selection |
| commit hash | Commit |
| author / committer | Account, keyed by the lower-cased email at the one git Provider instance `git` of the installation (ADR 0002, amendment "Account identity") |
| merge commit | Commit (its parent set; not a Change Request) |
| clone / fetch | (not a domain concept; decision (Product Owner, 2026-12-02): the Operator runs `git clone --mirror` once and `git remote update` before each run, and the backend reads that mirror clone at the path `clone` of the Source configuration; the backend itself clones and pulls nothing in v1.0, and anti-sleep handling for a laptop stays after v1.0 ([`roadmap.md`](../../docs/project/roadmap.md), deferred decision "Automatic clone and pull")) |

`gix` uses this mapping and defines nothing new above it.
