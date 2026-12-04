# CONTEXT — binocular-indexer-github

Maps GitHub's wording onto the Glossary ([`../../CONTEXT.md`](../../CONTEXT.md)). GitHub
terms are *provider* terms — the domain never uses them, and the glossary's `_Avoid_` hints
already forbid some.

| GitHub term | glossary term |
|---|---|
| pull request | Change Request |
| issue | Issue |
| comment | Note |
| user / login | Account |
| workflow run / action run | Pipeline Run |
| commit sha | Commit |
| branch / tag | Ref |
| milestone | Milestone |
| label | Label |
| "#12" in text | Mention (a Link may be derived from it) |

The syntax of a Mention is provider-specific. This module implements the port
`MentionFinder`, so GitHub's `#12` is decoded here, not in `core`; `core` calls
`MentionFinder` on the stored text whenever `core` rebuilds the Links, and a Mention is
never a Fact ([`links.md`](../../docs/architecture/domains/links.md), section
"Mention").

A GitHub **repository** plays the role a GitLab *project* plays: one Binocular **Project**
binding its Sources. GitHub **Projects** (the boards) map to nothing, deliberately.
