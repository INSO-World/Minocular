---
name: write-docs
description: >
  Writing or changing a doc: a file in `docs/`, a `README.md`, a `CONTEXT.md` or a Mermaid
  diagram. Applies the writing rules, the STE rules for human-facing files and the placement
  rule, then runs the doc checks.

  Trigger before the first edit of such a file, and again before you report the work as done.
---

# Write docs

The docs fix the scope of the program, so every sentence must have exactly one reading for every colleague who reads it. Apply the rules below to every sentence you add or change in `docs/`, in every `README.md`, in `CONTEXT.md` and in the module `CONTEXT.md` files.

## Steps

1. **Place the doc.** Use "Where a doc goes". Done when you can name the one home of each statement that you add.
2. **Write.** Apply "Rules" to every sentence. Apply "Human-facing files" to the files that section lists. Done when every sentence names its actor and its referent.
3. **Check.** Run `python3 .agents/skills/write-docs/check_docs.py` from the repository root. Done when the script prints no `BROKEN`, `MISSING`, `NO IMPORT`, `GLOSSARY`, `NOT IN DIAGRAM` or `MERMAID FAIL` line. The workflow `docs.yml` runs the script with `--strict` on each pull request, which makes `NOT CHECKED` an error. Fix each warning line, or justify the warning in one line in your report.
4. **Read each changed sentence alone,** without its neighbours. Done when a reader who sees only that sentence can name every actor, object, condition and value in it. Search your diff for the words in rules 1 and 4 and replace every hit.
5. **Walk the checklist** "A change that touches behaviour" when the change touches behaviour.

## Rules

1. **Name the referent every time.** Write the noun, never a pointer to an earlier sentence. Replace "same", "the latter", "as above", "this", "it", "that", "those", "the old one", "the other" with the thing itself: "the same two steps" becomes "the Reset steps 1 and 2 of ADR 0005".
2. **Make every table row stand alone.** Each row states its complete starting point, action and result. A row never begins with "Same", "As before" or "Ditto", and never depends on the row above it. If two rows share a starting point, repeat it, or cite the row number (`as in row 3`).
3. **Use the glossary terms exactly.** `CONTEXT.md` defines each term. Use one term for one meaning, with its capitalisation, and none of its `_Avoid_` words. Define a new term in `CONTEXT.md` in the same change that first uses it, or write out plainly what is meant.
4. **State conditions, values and bounds.** Write "when no Source of the Project holds a Fact or a Checkpoint", not "when the Project is empty" without that definition. Give units, inclusive or exclusive ends, time zones and counts. Replace "normally", "usually", "mostly", "small", "large", "fast", "recent", "soon" and "etc." with the condition or the number.
5. **Say who acts and what happens.** Name the actor (the user, `core`, the CLI, the store) in each sentence about behaviour, and use active voice. Write "`core` rejects the run" instead of "the run is rejected".
6. **Give each decision one home and cite it.** Link to the ADR, glossary entry or diagram that owns a statement (see the ownership table in the root `AGENTS.md`). Never restate a decision in different words elsewhere. One exception: a human-facing file may summarise a rule in one sentence when a link to the owner follows at once (STE rule 6 below).
7. **Use normative words with their fixed meanings.** "Must" is a requirement, "must not" a prohibition, "may" a permission, "is" a fact. A statement that is a proposal says so with the marker of rule 11, for example "Proposal (BF, 2026-12-18):", until the team accepts it.
8. **Put examples next to the rule, with concrete values.** Use real dates, names and counts (`--until 2024-12-31` becomes `2025-01-01T00:00Z`).
9. **Mark what is undecided.** Write "Undecided:" with the question and the trigger that settles it. Never leave a gap that a reader could fill with a guess.
10. **Write cardinalities in UML notation.** Every UML diagram, and every other diagram that states how many things of one kind relate to things of another kind, writes each cardinality as a UML multiplicity: `1`, `0..1`, `0..*`, `1..*`, or a range such as `2..5`. Never use crow's-foot symbols and never words such as "exactly 1", "1 or more" or "0 or more". In Mermaid, draw a class or entity diagram as a `classDiagram` with the multiplicity at each end of each line, for example `FileChange "0..*" --> "1" Commit : changed in`; in a `flowchart`, end the label of a line with the multiplicity at the target, for example `binds 1..*`.
11. **Sign each new proposal and each new decision.** Each marker "Proposal" or "Decision" that a change adds starts its parenthesis with the short name of each person who proposes or decides, and ends the parenthesis with the date. A role, a meeting or an issue may stand between the short names and the date. Examples: `Proposal (BF, 2026-12-18):`, `Decision (MS, Product Owner, 2026-12-02, issue #7):`, `Decision (BF, MS, review meeting, 2026-11-24):`. The table in [`engineering-practices.md`](../../../docs/project/engineering-practices.md), section "Short names", is the one home of the short names. A person without a row adds the row in the change that first uses the short name of the person. An agent writes the short name of the human who gave the task. A marker that a change added before 2026-12-18 keeps its form: nobody adds a short name to the marker, also when a change edits the sentence of the marker.

## Human-facing files

These files are for people: the root `README.md`, `docs/README.md`, every module `README.md`, every page in the `docs/` folder of a module, `docs/architecture/how-indexing-works.md` and `docs/architecture/where-does-my-change-go.md`. Write them in Simplified Technical English (STE), with this subset:

1. A sentence has at most 20 words in a step and at most 25 words in a description. A sentence holds one idea. A paragraph has at most 6 sentences.
2. Use the simple present tense and the active voice. Use articles (`the`, `a`).
3. One word means one thing: the glossary term, never a synonym.
4. Use no idioms, no "etc.", no slang and no marketing words. Use one plain verb instead of a phrasal verb: "start", not "kick off".
5. Say who does what. The markers `Proposal (…):`, `Decision (…):` and `Undecided:` stay as in rules 7, 9 and 11.
6. A README may summarise a rule or a term in one sentence when a link to the owner follows at once. The owner wins when the two differ.

There is no approved-word list and no formal STE checker.

## What the check script covers

| Warning | The script reports | Rule |
|---|---|---|
| `LONG` | A sentence in a human-facing file that has more than 25 words, or more than 20 words in an item of a numbered list. The script treats each item of a numbered list as a step. Justify the warning when the item is a description of at most 25 words. | STE rule 1 |
| `PARAGRAPH` | A paragraph of more than 6 sentences in a human-facing file. | STE rule 1 |
| `VAGUE` | "normally", "usually", "mostly", "small", "large", "fast", "recent", "soon" or "etc.". | Rule 4, STE rule 4 |
| `POINTER` | "same", "the latter", "as above", "the old one" or "the other". | Rule 1 |
| `ROW` | A table row that starts with "Same", "As before" or "Ditto". | Rule 2 |
| `CARDINALITY` | In a Mermaid block, a crow's-foot symbol, "exactly 1", "0 or more" or "1 or more". | Rule 10 |
| `UNSIGNED` | A new marker "Proposal" or "Decision" before a colon or a parenthesis that names no short name of the table in `engineering-practices.md`, section "Short names". A marker is new when its date is 2026-12-18 or later, or when the marker has no date and the file holds more copies of the marker than at the merge base with `origin/develop`. | Rule 11 |

`VAGUE`, `POINTER` and `UNSIGNED` report only a sentence that differs from the merge base with `origin/develop`. The option `--all` makes the script report every sentence. `VAGUE`, `POINTER`, `UNSIGNED`, `ROW` and `CARDINALITY` cover `docs/` (without `docs/research/` and `docs/review/`), every `README.md` and every `CONTEXT.md`.

The script does not check the words "this", "it", "that" and "those" of rule 1. The script does not check a rule that needs judgement, for example the glossary terms, the actor of a sentence or the one home of a decision. The author checks each of these rules in step 4.

## Where a doc goes

- A doc or a diagram that spans more than one module, or that states a decision, goes in `docs/`. Diagrams go in `docs/architecture/`.
- A doc about one module goes in the `README.md` of the module. When the README would exceed about 60 lines, the extra pages go in a `docs/` folder of the module.
- A fact that people and agents share goes in the README. The module `AGENTS.md` imports the README with `@README.md` and keeps only what agents alone need: the section "Docs" and the section "Vocabulary".
- A diagram of the inside of one module goes in the README of the module, and only where an existing doc already describes the structure in words.
- A rule or a decision has one home. Every other place links to the home (rule 6).

## A deprecated doc

A doc, or a part of a doc, is deprecated when another home owns its content: the code or another doc. A deprecated doc carries YAML front matter before its title, and a bold notice as the first paragraph after its title. Examples: `docs/architecture/ports.md` is partly deprecated, and `docs/review/2026-11-23-concept-review.md` is deprecated. An ADR keeps its own `status` (`accepted` or `proposed`), and this section does not cover an ADR.

| Key | Value |
|---|---|
| `status` | `"deprecated"` when the whole doc is deprecated; `"partly deprecated"` when a part of the doc stays in force |
| `deprecated-on` | The date of the deprecation, for example `"2026-12-02"` |
| `superseded-by` | The home that owns the deprecated content now |
| `deprecated` | Only with `"partly deprecated"`: the deprecated part, named so that a reader finds each deprecated statement |
| `in-force` | Only with `"partly deprecated"`: every part of the doc that stays in force |
| `citations` | Optional: the citations of the doc that stay valid, for example the numbers of the decisions of a review |

- The bold notice starts with `**Deprecated on <date>: <deprecated part>.**`, or with `**Deprecated on <date>.**` for a whole doc. The notice names the home of `superseded-by` and states that the home is right when the doc and the home disagree.
- A disagreement between a deprecated statement and its home is no drift ([`engineering-practices.md`](../../../docs/project/engineering-practices.md), section "Drift between the docs and the code").
- The header of a table column that holds deprecated content contains the word "deprecated", for example "Inbound port (deprecated signature)" in `docs/architecture/use-cases.md`.

## A change that touches behaviour

- The ADR, `CONTEXT.md`, the matching diagram in `docs/architecture/` or in the README of the module, and `docs/project/roadmap.md` agree, in the same change.
- Each new scenario is a complete table row (rule 2) that can become a contract test.
- Mermaid diagrams parse. The check script runs `mmdc` on every block.
- Each changed sentence agrees with the code. A disagreement is drift: change neither the sentence nor the code, and follow [`engineering-practices.md`](../../../docs/project/engineering-practices.md), section "Drift between the docs and the code".
