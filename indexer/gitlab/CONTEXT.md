# CONTEXT — binocular-indexer-gitlab

Maps GitLab's wording onto the same canonical Glossary terms as GitHub
([`../../CONTEXT.md`](../../CONTEXT.md)) — one term per meaning, two providers.

| GitLab term | glossary term |
|---|---|
| merge request | Change Request |
| issue | Issue |
| comment | Note |
| user / username | Account |
| pipeline / job | Pipeline Run |
| commit sha | Commit |
| branch / tag | Ref |
| "#12" in text | Mention |

Mention syntax is provider-specific; this module implements the port `MentionFinder`, as
`indexer/github` does, and `core` calls `MentionFinder` on the stored text whenever `core`
rebuilds the Links ([`links.md`](../../docs/architecture/domains/links.md), section
"Mention").

The GitLab **project** maps to one Binocular **Project** binding its three Sources
(VCS, ITS, CI) at a shared path — the provider container dissolves into our typed
Sources (see the glossary's Project).
