# <Domain area>

> Domain area `<area>` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), section "<section>": <the glossary terms that the domain area owns, by name>. Ports ([`ports.md`](../ports.md)): <the ports that carry the data of the domain area, by name>. The model across the domain areas: [`domain-model.md`](../domain-model.md).

The header names terms and ports and defines neither: `CONTEXT.md` owns each term ([`write-docs`](../../../.agents/skills/write-docs/SKILL.md), rule 3), and `ports.md` owns each port and its contract suite. The code of the domain area lives in the package `at.ac.inso.busy.binocular.core.<area>` ([`implementation/README.md`](../implementation/README.md), section "Package names").

## Purpose

One or two sentences: what the domain area means to a user of [`stakeholders.md`](../../project/stakeholders.md).

## Where the rules are *(only while another file owns the rules)*

One line per file that owns a rule of the domain area today, such as an ADR or [`indexing-run.md`](../indexing-run.md), with what the file owns. A contributor moves a rule into a `## <topic>` section of this file only when the owning file gives up the rule in the same change.

## <topic>

One section per topic, each the home of its rules; every other file links to the section by its heading. A rule that the Product Owner accepted starts with "Decision (Product Owner, <date>)", a rule not yet accepted with "Proposal:", an open question with "Undecided:" ([`write-docs`](../../../.agents/skills/write-docs/SKILL.md), rules 7 and 9). A scenario is a complete table row with its starting point, what happens and the result ([`write-docs`](../../../.agents/skills/write-docs/SKILL.md), rule 2), so that the row can become a test.

## Invariants *(only when the domain area owns an invariant)*

The rows of the invariants that the domain area owns, with the columns and the numbers of the index in [`domain-model.md`](../domain-model.md), section "Invariants". A new invariant takes the next free number and gets its row in the index in the same change.

## Deviations from the Legacy backend *(optional)*

Each place where the answer of the Legacy mount for the domain area differs from the answer of the old backend: the old answer, the new answer, and the constraint of [`vision.md`](../../project/vision.md) or the ADR that allows the difference.

## Out of scope *(optional)*

What the domain area does not handle, with the domain area or the Maven module that handles it instead.
