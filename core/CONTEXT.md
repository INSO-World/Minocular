# CONTEXT — binocular-core

This module implements the domain language in the shared glossary
([`../CONTEXT.md`](../CONTEXT.md)): Project, Source, Fact, Link, Checkpoint, Run mode and
the rest. It contributes no provider-specific vocabulary, so it defines nothing new above
the glossary.

Terms that belong to the framework-free *boundary* rather than the domain — the abstract
outcomes an outbound call may return (`throttled until`, `unauthorized`, `unavailable`)
and the typed Checkpoint variants — are defined in code and referenced from the glossary's
"Indexing" section.
