# Research: AGENTS.md, CONTEXT.md and architecture-doc freshness for agent-heavy repos

Researched 2026-11-06 for the Kotlin/Spring Boot multi-module Maven project (hexagonal + DDD, part-time contributors, heavy AI-agent use).
Evidence labels: **[P]** primary (owning project/vendor), **[P-local]** primary, read from the local plugin copy, **[T]** tested locally by me (scratch dir, not in repo), **[S]** secondary, **UNVERIFIED** = could not confirm.
Versions seen: Claude Code 2.1.318 (docs fetched today), Mermaid docs 12.3.0, mattpocock/skills 1.3.1.

## 1. Summary

### AGENTS.md (one root + one per Maven module)

DO
- Keep it to what the agent cannot derive from the code: exact build/test/single-test commands, gotchas, non-obvious conventions, the reason behind a choice.
- Put repo-wide rules in the root file, module-specific rules (what the module may depend on, how to test it) in the module file. Nearest file is the most specific.
- Stay short: Anthropic targets under 200 lines per instruction file; Codex hard-caps combined AGENTS.md at 32 KiB by default.
- Use pointers ("before touching X read docs/architecture/Y.md") instead of inlining reference material.
- Make instructions verifiable ("run `mvn -pl :mod -am test`"), and enforce must-never-fail rules by hook/CI, not prose.
- Review AGENTS.md changes in PRs like code; prune on model upgrades; run `/doctor prompt-audit` periodically.

DON'T
- Don't paste directory trees, dependency lists, or architecture overviews. Anthropic's `/doctor` cuts exactly these, and the only controlled study found overviews unhelpful.
- Don't auto-generate it and commit it unreviewed (study: LLM-generated files did not help and raised cost >20%).
- Don't duplicate the same rule in root and module files, or in AGENTS.md and CLAUDE.md. Contradictions are resolved "arbitrarily" by Claude.
- Don't rely on "closest wins" in Claude Code: it concatenates, it does not override.
- Don't add IMPORTANT/ALL-CAPS; if a rule has zero exceptions make it a hook.

### CONTEXT.md

DO
- Treat "CONTEXT.md" as a **convention, not a standard**: no vendor spec defines it. In Matt Pocock's skills it was the DDD domain-glossary file (per bounded context) and was **renamed to GLOSSARY.md in skills 1.3.0 (Aug 2026)**.
- For this project: use `GLOSSARY.md` (+ `GLOSSARY-MAP.md` for multiple contexts) for ubiquitous language, and `docs/adr/` for decisions. Keep module boundary/dependency description in the module's AGENTS.md + architecture docs, not in the glossary.
- Keep the glossary opinionated (`_Avoid_:` synonyms), 1-2 sentence definitions, domain terms only.

DON'T
- Don't use `CONTEXT.md` as a free-form per-module "everything about this module" file. Upstream explicitly forbids implementation details, specs and scratch notes in the glossary.
- Don't create `CONTEXT.md` expecting tools to auto-load it: Claude Code, Codex and agents.md define no such file.
- Don't record every decision as an ADR; only hard-to-reverse + surprising + real trade-off.

### Architecture docs / Mermaid

DO
- Treat diagrams as checked artifacts: syntax-validate in CI (mermaid.parse or `mmdc`), check structural invariants (every Maven module appears in the module diagram), run on every PR.
- Put the "when you change X update Y" rule in a path-scoped `.claude/rules/*.md` or the module AGENTS.md; back it with a Stop hook (blocks finishing) and CI (blocks merging).
- Prefer plain `flowchart` / `sequenceDiagram` for portability; use native `C4*` only if you accept its manual layout and unsupported features.
- Pin the Mermaid version in CI and compare to the renderer you publish on (GitLab: Mermaid 12; GitHub: unpublished, check with an `info` block).

DON'T
- Don't rely on CLAUDE.md/AGENTS.md prose alone to keep docs fresh ("Claude is allowed to decide a guideline doesn't apply").
- Don't rely on a `PostToolUse` Edit/Write hook alone: it does not fire when a Bash command or outside process rewrites a file.
- Don't hand-maintain what can be generated (module list from `pom.xml`).
- Don't assume `mermaid.parse` works in plain Node for all diagram types (C4 failed without a DOM, see 5.3).

## 2. AGENTS.md

### 2.1 Format and resolution
- Format is "just standard Markdown", no required fields, any headings. [P] https://agents.md (FAQ)
- Suggested sections: project overview, build/test commands, code style, testing instructions, security considerations; plus commit/PR rules, gotchas, deployment. [P] https://agents.md
- Stewardship: originated across OpenAI Codex, Amp, Google Jules, Cursor, Factory; "now stewarded by the Agentic AI Foundation under the Linux Foundation". [P] https://agents.md
- Nested files: "Agents automatically read the nearest file in the directory tree, so the closest one takes precedence". FAQ: "The closest AGENTS.md to the edited file wins; explicit user chat prompts override everything." [P] https://agents.md
- Agents.md site gives **no size guidance** and no anti-pattern list (silent). [P] https://agents.md
- It also says agents will run test commands listed in it and fix failures before finishing. [P] https://agents.md (FAQ)
- Real implementations differ from "wins":
  - Codex: walks from project root down to cwd, at most one file per directory, **concatenates root-to-leaf**; closer files "override" only because they appear later in the prompt; stops adding at `project_doc_max_bytes` (**32 KiB default**). [P] https://developers.openai.com/codex/guides/agents-md
  - Claude Code: all discovered files are **concatenated, not overriding**; nearer content is read last. Contradictions: "Claude may pick one arbitrarily". [P] https://code.claude.com/docs/en/memory.md ("How CLAUDE.md files load", "Write effective instructions")
- Migration tip from the spec: rename existing file to AGENTS.md and symlink the old name (`ln -s AGENTS.md AGENT.md`). [P] https://agents.md (FAQ)

### 2.2 Relation to CLAUDE.md (Claude Code)
Verified against the current docs, https://code.claude.com/docs/en/memory.md (section "AGENTS.md"):
- Claude Code reads `AGENTS.md` natively **since v2.1.277**, but by default **only when there is no `CLAUDE.md`/`.claude/CLAUDE.md`/`CLAUDE.local.md` in the working directory or any parent**. With both present it reads CLAUDE.md files only.
- `~/.claude/CLAUDE.md`, managed CLAUDE.md and `.claude/rules/` do **not** count for that check (they keep loading alongside AGENTS.md).
- Preferred bridge when you also want CLAUDE.md: a `CLAUDE.md` containing `@AGENTS.md` plus Claude-only notes below it. `@path` imports resolve relative to the importing file, max 4 hops, and **do not reduce context cost**.
- Symlink `ln -s AGENTS.md CLAUDE.md` also works, but Edit/Write refuse to write through a symlink (they redirect to the target), and on Windows the docs say to use the import instead (symlinks need admin/Developer Mode; Git may check them out as a text file).
- Setting **Project instructions** (`/config`, or `pluginConfigs."cc-plugin-agents-md@builtin".options.instructionFiles` in user/managed settings; ignored in project settings) has values `claude-md-or-agents-md` (default), `claude-md-and-agents-md`, `claude-md`, `managed-only`.
- Subdirectory loading: nested `AGENTS.md` loads when Claude opens a file there with the Read tool and that subdirectory has no CLAUDE.md of its own (only in the "no CLAUDE.md anywhere above" mode). Nested CLAUDE.md files load on demand when Claude reads/writes/edits a file in that subdirectory.
- Differences: `InstructionsLoaded` hooks do not fire for an AGENTS.md read via the setting (they do for one imported/symlinked from CLAUDE.md); `AGENTS.local.md`, `AGENTS.override.md` and `.agents/` are not read; a contributor's gitignored `CLAUDE.local.md` silently switches Claude off AGENTS.md unless the setting is `claude-md-and-agents-md`.
- Implication for this repo (inference from the table, **not tested**): with a root `CLAUDE.md` present and default settings, per-module `AGENTS.md` files are probably not loaded by Claude Code. Two safe layouts: (a) no CLAUDE.md anywhere, AGENTS.md only; (b) a one-line `@AGENTS.md` CLAUDE.md next to every AGENTS.md (root and each module).
- Claude Code docs also describe `.claude/rules/*.md` with `paths:` frontmatter that load only when matching files are touched; the right place for path-targeted rules instead of growing AGENTS.md. [P] https://code.claude.com/docs/en/memory.md ("Organize rules")

### 2.3 Size, content, anti-patterns
- "Target under 200 lines per CLAUDE.md file. Longer files consume more context and reduce adherence." Startup warns above that. [P] https://code.claude.com/docs/en/memory.md
- What belongs (Anthropic): exact test/typecheck/lint commands and how to run one test file; places where code is misleading; decisions not in the repo; anything corrected twice. [P] https://code.claude.com/docs/en/best-practices.md ("Keep CLAUDE.md short")
- What does not: "Describe your architecture and file layout in CLAUDE.md" is listed under advice that is *gone*: "Claude reads the repo itself. Only write down what isn't in there." [P] https://code.claude.com/docs/en/best-practices.md (last table)
- `/doctor` proposes cutting "directory layouts, dependency lists, and architecture overviews", keeps "pitfalls, rationale, and conventions that differ from tool defaults". [P] https://code.claude.com/docs/en/memory.md ("My CLAUDE.md is too large")
- Subdirectory/rules files over a per-file limit are truncated with a note to read the rest; later instructions are then absent from context. [P] same page, "Claude ignores the end of my subdirectory CLAUDE.md"
- Large-repo guidance: root = rules that apply everywhere; per-directory file = that area's conventions; treat edits "like any other documentation change" in PRs; optionally a Stop hook that proposes updates. [P] https://code.claude.com/docs/en/large-codebases.md
- Evidence from research (arXiv preprint, not known to be peer reviewed): context files "does not generally improve task success rates, while increasing inference cost by over 20%"; holds for LLM-generated and developer-written files; instructions are followed, but "repository overviews ... are not helpful"; useful for "non-standard coding practices". [P-preprint] https://arxiv.org/abs/2602.11988 (Gloaguen et al., 2026-02-12)
- Matt Pocock's `writing-for-agents` [P-local] (`skills/productivity/writing-for-agents/SKILL.md`; same text on https://github.com/mattpocock/skills):
  - *Context load*: every always-loaded line costs tokens whether or not it fires; use pointers whose wording carries the trigger.
  - *Cache*: the environment (`package.json`/pom, config, directory layout, `--help`) is a source of truth; restating it is a cache that goes stale. Cache only what cannot be found by looking.
  - *Sprawl*, *sediment* (stale layers because adding feels safe), *no-ops* (instructions the model already obeys), *negation* ("don't X" makes X more available; state the positive target).
  - `retro` skill: CLAUDE.md/AGENTS.md "should be used incredibly sparingly, usually only for navigation pointers"; mechanical violations get a deterministic check (linter rule, hook, CI) not a prose rule; judgement calls go to a separate CODING_STANDARDS file read at review. [P-local] `skills/engineering/retro/SKILL.md`
- Enforcement vs guidance: CLAUDE.md is "context, not enforced configuration"; "If you keep adding emphasis ... that's a sign the line belongs in a hook". [P] https://code.claude.com/docs/en/memory.md, https://code.claude.com/docs/en/best-practices.md

### 2.4 Suggested split for this repo
- Root AGENTS.md: build/test commands (`mvn` incl. single module/test), module list pointer, hexagonal dependency rule in one line each, doc-update rule (section 4), pointer to GLOSSARY.md, docs/adr, docs/architecture.
- `<module>/AGENTS.md`: what this module is allowed to depend on, how to test it, module-specific gotchas. Not a restatement of the module's package layout.
- Arguably the dependency direction should ALSO be a deterministic check (ArchUnit-style test or Maven enforcer); I did not research those tools (not verified).

## 3. CONTEXT.md and friends

### 3.1 What the primary sources say
- agents.md, Claude Code docs (memory, best-practices, large-codebases) and Codex docs contain **zero** mentions of `CONTEXT.md` (grep of fetched pages). It is not a vendor-defined file.
- In the mattpocock skills, `CONTEXT.md` was the **domain glossary / ubiquitous-language file of one bounded context**. The old format file (`CONTEXT-FORMAT.md`, read at https://raw.githubusercontent.com/mattpocock/skills/d80fa0f4~1/skills/engineering/domain-modeling/CONTEXT-FORMAT.md) had: `# {Context Name}`, a 1-2 sentence description, `## Language` with `**Term**:` definitions and `_Avoid_:` synonyms; single context = one root `CONTEXT.md`; multi-context = `CONTEXT-MAP.md` listing contexts with links plus a "Relationships" section (the DDD context map).
- **Rename**: in 1.3.0 "Rename the `CONTEXT.md`/`CONTEXT-MAP.md` domain-doc convention to `GLOSSARY.md`/`GLOSSARY-MAP.md` everywhere the skills read and write it ... the skills only look for `GLOSSARY.md`/`GLOSSARY-MAP.md` going forward." [P-local] `CHANGELOG.md` (PR #1120); upstream commit d80fa0f4, 2026-08-15, "rename CONTEXT.md/CONTEXT-MAP.md convention to GLOSSARY.md/GLOSSARY-MAP.md". [P] https://api.github.com/repos/mattpocock/skills/commits/d80fa0f4 ; upstream `main` tree has no CONTEXT.md, has root `GLOSSARY.md` and `domain-modeling/GLOSSARY-FORMAT.md`. [P] https://api.github.com/repos/mattpocock/skills/git/trees/main?recursive=1
- Upstream README still says its example "is still named `CONTEXT.md` at that pinned commit, from before the skills renamed the convention". [P] https://github.com/mattpocock/skills/blob/main/README.md
- Current rules (`domain-modeling/SKILL.md`, `GLOSSARY-FORMAT.md`) [P-local]:
  - "`GLOSSARY.md` should be totally devoid of implementation details. Do not treat it as a spec, a scratch pad, or a repository for implementation decisions."
  - Be opinionated (one canonical word, others under `_Avoid_`); definitions 1-2 sentences, "what it IS, not what it does"; only project-specific terms, no general programming concepts; group under subheadings.
  - Files created lazily. Multi-context: `GLOSSARY-MAP.md` at root pointing to `src/<ctx>/GLOSSARY.md`, with ADRs in `docs/adr/` (system-wide) and `src/<ctx>/docs/adr/` (context-specific).
  - Active behaviours: challenge terms that conflict with the glossary, sharpen fuzzy terms, probe with concrete scenarios, cross-check code against stated behaviour, update glossary inline when a term resolves.
- `grill-with-docs` is a one-line skill that invokes `grilling` + `domain-modeling`; `grilling` = rounds of numbered questions each with a recommended answer, facts looked up by subagents, decisions put to the human. [P-local] `skills/engineering/grill-with-docs/SKILL.md`, `skills/productivity/grilling/SKILL.md`
- Consumer-side contract (`setup-matt-pocock-skills/domain.md`): read root `GLOSSARY.md` or `GLOSSARY-MAP.md`, plus ADRs touching the area; proceed silently if missing; use glossary vocabulary in outputs; flag contradictions with ADRs. [P-local]
- Upstream's own docs page on the skill reports: glossary and ADR files may silently not be written when the skill is run inside another orchestration layer (known, unfixed); and "Not everyone agrees that this improves agent performance ... the value goes to the humans." [P-local] `docs/engineering/grill-with-docs.md`
- Motivation in README: shared language makes agents less verbose ("materialization cascade" vs a paragraph). [P] https://github.com/mattpocock/skills/blob/main/README.md ("#2: The Agent Is Way Too Verbose")

### 3.2 ADR format [P-local] (`domain-modeling/ADR-FORMAT.md`)
- `docs/adr/0001-slug.md`, sequential, directory created lazily. Template is a title + 1-3 sentences (context, decision, why). Optional: Status frontmatter (`proposed | accepted | deprecated | superseded by ADR-NNNN`), Considered Options, Consequences.
- Offer an ADR only if **all three**: hard to reverse, surprising without context, result of a real trade-off. Qualifies: architectural shape, integration patterns between contexts, lock-in technology, boundary/scope decisions ("explicit no-s"), deliberate deviations, non-visible constraints, non-obvious rejected alternatives.

### 3.3 Where sources disagree or are silent
- "CONTEXT.md" in other ecosystems is sometimes a per-directory context/boundary file for agents. **UNVERIFIED**: I found no primary source defining that; treat any such use as local convention. The only primary-source CONTEXT.md is the (now renamed) glossary.
- Upstream distinguishes *glossary of one bounded context* from *context map* (`GLOSSARY-MAP.md`). Module boundaries/dependency rules are covered by neither; they belong to AGENTS.md + architecture docs + ADRs.

## 4. Architecture docs that do not go stale

### 4.1 What the sources support
- Anthropic: deterministic enforcement belongs in hooks/permissions, not memory files. [P] https://code.claude.com/docs/en/best-practices.md ("Enforce the rules that can't have exceptions") and https://code.claude.com/docs/en/memory.md ("treat them as context, not enforced configuration")
- Path-scoped rules load only when Claude touches matching files, ideal for "if you edit pom.xml or `*/application` packages, update docs/architecture/*". [P] https://code.claude.com/docs/en/memory.md ("Path-specific rules")
- Upstream pattern (skills repo itself): AGENTS.md states "whenever you add/rename/change X, re-read and update Y, otherwise the router lies"; and `retro` says to prefer building a deterministic check over prose. [P-local] `AGENTS.md`, `skills/engineering/retro/SKILL.md`

### 4.2 Recommended 3-layer enforcement (design, built from the verified pieces)
1. **Instruction (soft)**. One line in root AGENTS.md (or a `.claude/rules/architecture.md` with `paths: ["**/pom.xml", "docs/architecture/**", "**/src/main/**"]`): "When you add/remove/rename a Maven module, change a port/adapter or a cross-module dependency, update the matching diagram under docs/architecture in the same change; run `scripts/check-docs.py`."
2. **Harness (medium)**:
   - `PostToolUse` matcher `Edit|Write`: script reads stdin JSON (`tool_input.file_path`), exits 2 with a stderr hint when `pom.xml`/diagram sources changed. Exit 2 on PostToolUse only "shows stderr to Claude; the tool already ran". [P] https://code.claude.com/docs/en/hooks.md ("Exit code 2 behavior per event")
   - `Stop` hook: run the check script; `exit 2` (stderr to Claude) prevents finishing. Guards: `stop_hook_active` input; **8 consecutive continuations cap** (override via `CLAUDE_CODE_STOP_HOOK_BLOCK_CAP`). [P] https://code.claude.com/docs/en/hooks.md (Stop), https://code.claude.com/docs/en/best-practices.md ("Enforce the check with a Stop hook")
   - Minimal config: `{"hooks":{"Stop":[{"hooks":[{"type":"command","command":"python3 -I scripts/check-docs.py 1>&2 || exit 2"}]}]}}` (same shape as the documented typecheck example, not run here).
   - Caveat: a `PostToolUse` `Edit|Write` hook does not fire when a Bash command or outside process rewrites the file; `FileChanged` exists for on-disk watching (stderr to user only). [P] https://code.claude.com/docs/en/hooks.md (PostToolUse)
   - `command`/`http` hooks are deterministic; `prompt`/`agent` hooks ask another model and are not. [P] https://code.claude.com/docs/en/best-practices.md
   - Hooks are per-contributor settings unless committed in `.claude/settings.json`; they bind Claude Code only, not Codex/Cursor/humans.
3. **CI (hard, agent-agnostic)**: the same script plus Mermaid syntax validation on every PR (section 5.3); `claude`'s `--bare` mode skips hooks and CLAUDE.md, so CI cannot assume them. [P] https://code.claude.com/docs/en/best-practices.md

### 4.3 Practical drift checks (cheap to expensive)
- Syntax: every ```` ```mermaid ```` block parses (5.3). Tested.
- Module coverage: every `<module>` (recursive) artifactId appears in `docs/architecture/modules.md`. Tested prototype:

```python
# scripts/check-modules.py  (tested on a 2-module fixture: exit 0 when covered, exit 1 naming the missing module)
import pathlib, re, sys, xml.etree.ElementTree as ET
NS = {"m": "http://maven.apache.org/POM/4.0.0"}
def artifact_ids(pom):
    root = ET.parse(pom).getroot()
    yield root.findtext("m:artifactId", namespaces=NS)
    for mod in root.findall("m:modules/m:module", NS):
        yield from artifact_ids(pom.parent / mod.text / "pom.xml")
doc = pathlib.Path("docs/architecture/modules.md").read_text()
missing = [a for a in list(artifact_ids(pathlib.Path("pom.xml")))[1:] if not re.search(rf"\b{re.escape(a)}\b", doc)]
if missing: sys.exit("Modules missing from docs/architecture/modules.md: " + ", ".join(missing))
```
  Limits: matches by word in the file (a mention in prose counts); does not detect deleted modules still drawn (add the reverse check) and does not verify edges.
- Edges: derive `<dependency>` edges between reactor modules from poms and compare with diagram arrows (not built; the strongest module-level drift check).
- Naming: diagram node IDs equal artifactIds; use `GLOSSARY.md` terms in labels (grep for `_Avoid_` terms in docs).
- Generation instead of checking: Spring Modulith's `Documenter` "will generate a C4 component diagram containing all modules" and canvases, but it works on application modules (packages) of a Spring Modulith app, not Maven reactor modules, and I did not verify its output format. [P] https://docs.spring.io/spring-modulith/reference/documentation.html ; fit for this project **UNVERIFIED**.

## 5. Mermaid

### 5.1 Diagram types for the views
| View | Suggested type | Notes / source |
|---|---|---|
| System context, container, component | `C4Context`, `C4Container`, `C4Component` (native) or plain `flowchart` with subgraphs | https://mermaid.js.org/syntax/c4.html |
| Dynamic flow | `sequenceDiagram` (stable, widely rendered) or `C4Dynamic` | https://mermaid.js.org/syntax/sequenceDiagram.html |
| Module/dependency graph | `flowchart LR/TD` with subgraphs per layer | https://mermaid.js.org/syntax/flowchart.html |
| Deployment | `C4Deployment` or `architecture-beta` | architecture is Beta, below |

### 5.2 Native C4 support and maturity
- Yes: five types supported: System Context (`C4Context`), Container (`C4Container`), Component (`C4Component`), Dynamic (`C4Dynamic`), Deployment (`C4Deployment`); syntax "compatible with plantUML" (C4-PlantUML). [P] https://mermaid.js.org/syntax/c4.html
- Limits stated by the docs: fixed styling; **no automatic layout**, position is controlled by statement order and `UpdateLayoutConfig($c4ShapeInRow, $c4BoundaryInRow)`; `Lay_U/D/L/R` not planned; "not supported in the short term": sprite, tags, link, legend, `AddElementTag/AddRelTag`, shape/line-style helpers; `RelIndex` ignores its index (order of statements decides). Wrapping is on by default since v11.17.1. [P] same page
- Maturity: the current C4 page carries no "beta"/"experimental" banner (grep of fetched page 12.3.0 and of `docs/syntax/c4.md` on `develop`), in contrast to `architecture-beta`, which has an explicit WARNING that syntax "may still change in a backwards-incompatible way". [P] https://mermaid.js.org/syntax/architecture.html. Absence of a banner is not a maturity guarantee; the unsupported-feature list is the real signal. Maturity beyond that: **UNVERIFIED** (issue tracker not reviewed).
- Practical reading: acceptable for context/container diagrams you hand-tune; for the module dependency graph prefer `flowchart`, which auto-lays-out and renders everywhere.

### 5.3 Validation in CI
- API: `mermaid.parse(text, {suppressErrors})` "validates graph definitions without rendering"; returns `{diagramType}`, throws on invalid input (or returns false with `suppressErrors: true`). [P] https://mermaid.js.org/config/usage.html ("Syntax validation without rendering")
- **Tested [T]** (mermaid 11.12.0, Node 26): in plain Node, `flowchart`, `sequenceDiagram`, `architecture-beta` parsed fine and invalid flowchart/C4 gave a parse error, but **a valid `C4Context` threw `DOMPurify.addHook is not a function`**. After creating a jsdom `window`/`document` globals before `import('mermaid')`, valid C4 returned `{diagramType:"c4"}` and invalid C4 gave a proper parse error. So a Node-only validator needs `jsdom`.
- CLI: `@mermaid-js/mermaid-cli` (`mmdc -i in.mmd -o out.svg`; `-i doc.md -o out.md` transforms Markdown with embedded diagrams; Docker image `minlag/mermaid-cli`). [P] https://github.com/mermaid-js/mermaid-cli (README). It drives headless Chromium via Puppeteer (README lists a Linux sandbox issue page for CI). **Tested [T]** (mmdc 12.2.0 with local Chrome via `-p puppeteer.json`, `--no-sandbox` arg): valid `.mmd` exit 0; invalid `.mmd` exit 1 with "Parse error on line N"; a Markdown file with one valid and one invalid block exit 1 with the parse error. So `mmdc -i docs/architecture/x.md -o /dev/null`-style runs work as a gate; write output to a temp dir.
- Version mismatch to watch: mmdc 12.2.0 bundles mermaid ^12.2.0 (12.3.0 installed); GitLab renders Mermaid 12; GitHub's version is not published in its docs. A diagram valid in CI may still fail on the host renderer.

### 5.4 Hosting/rendering
- GitHub: Mermaid renders in fenced ```` ```mermaid ```` blocks in Issues, Discussions, PRs, wikis and Markdown files; "You may observe errors if you run a third-party Mermaid plugin"; check the live version by rendering a block containing `info`. The docs do not state the version or which diagram types are supported. [P] https://docs.github.com/en/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams (source: https://raw.githubusercontent.com/github/docs/main/content/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams.md). C4 and `architecture-beta` rendering on github.com: **UNVERIFIED**.
- GitLab: "GitLab supports Mermaid version 12"; Mermaid blocks render in GitLab Markdown (README/wiki/issues); self-managed note: a `Cross-Origin-Resource-Policy: same-site|same-origin` header makes diagrams silently fail. [P] https://docs.gitlab.com/user/markdown/#mermaid (source: https://gitlab.com/gitlab-org/gitlab/-/raw/master/doc/user/markdown.md)
- GitLab Pages publishes static output of any site generator; its docs say nothing about Mermaid, so rendering Mermaid on a Pages site needs your own SSG plugin or client-side mermaid.js (**UNVERIFIED**: not tested). [P] https://docs.gitlab.com/user/project/pages/
- Size/complexity limits of Mermaid itself or of the GitHub/GitLab renderers: **UNVERIFIED** (not found in the pages I fetched).

## 6. Open questions / conflicts between sources
1. **"Closest wins" vs concatenation.** agents.md says the closest file takes precedence; Codex and Claude Code concatenate root-to-leaf and rely on position/recency; Claude warns contradictions may be resolved arbitrarily. Design for no contradictions between root and module files (module files add, never contradict).
2. **AGENTS.md vs CLAUDE.md in Claude Code.** Native AGENTS.md reading is conditional on having no CLAUDE.md anywhere above; the effect on per-module files when a root CLAUDE.md exists is inferred, not tested. Test once with `/context all` in a module directory.
3. **Architecture overviews: wanted or not?** Anthropic, the arXiv study and Pocock's "cache" rule say do not put architecture/file layout in always-loaded files; your goal (agents keep Mermaid docs current) needs only a pointer + update rule + enforcement, not the content. The Mermaid docs are for humans and for on-demand reading.
4. **CONTEXT.md naming.** Upstream renamed it to GLOSSARY.md in 1.3.0; external blog posts/older tutorials still say CONTEXT.md. The 1.3.0 changelog cites commit `006a52b`, whose API-reported message is "chore: rename repo's own CONTEXT.md to GLOSSARY.md" (the repo's own file only), while the full convention rename is commit `d80fa0f4`. Minor inconsistency in upstream metadata, no behavioural effect. First introduction date of CONTEXT.md upstream: **UNVERIFIED** (path history shows `CONTEXT-FORMAT.md` first at 2026-05-31, possibly a move).
5. **Does a glossary help agents?** Upstream's own docs concede the evidence is mixed ("the value goes to the humans"). No controlled study found; the arXiv study covered AGENTS.md-style files, not glossaries.
6. **Study caveats.** The arXiv paper is a preprint on SWE-bench-style Python tasks; generalising to Kotlin multi-module work is unproven. Its practical take-away (keep only non-standard practices; evaluate before adding) is consistent with Anthropic's guidance.
7. **Hooks cover only Claude Code.** Other agents/humans are covered only by CI. Hook caps: Stop-hook blocking stops after 8 consecutive continuations; so CI remains the authority.
8. **Mermaid C4 vs flowchart.** Native C4 is documented but with manual layout and a list of unsupported features; GitHub/GitLab support for each C4 type is unverified. Decide by rendering one test file on the actual host.

## 7. UNVERIFIED list
- GitHub's Mermaid version and whether `C4*` / `architecture-beta` render on github.com.
- Host-specific Mermaid size/complexity limits on GitHub/GitLab.
- Mermaid on GitLab Pages (docs silent; not tested).
- Mermaid C4 maturity beyond absence of a banner (issue tracker not reviewed).
- Claude Code behaviour for nested AGENTS.md when a root CLAUDE.md exists (inferred).
- Spring Modulith `Documenter` output format and suitability for a Maven-reactor layout.
- Any primary definition of CONTEXT.md as a per-module boundary file; earliest upstream CONTEXT.md date.
- ArchUnit / Maven Enforcer for dependency-direction checks (not researched).
- Peer-review status of arXiv 2602.11988.
