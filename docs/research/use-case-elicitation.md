# Use-case elicitation: how to brainstorm use cases with one stakeholder, define them precisely, and derive the data they need

Researched 2026-11-19 from primary sources. Opened and read in full text: Jacobson, Spence and Bittner, "Use-Case 2.0: The Guide to Succeeding with Use Cases" (Ivar Jacobson International, December 2011; copy at `businessanalystblog.squarespace.com/s/Use-Case2_0_Jan11.pdf`, because `ivarjacobson.com` returned HTTP 404); OMG, "Unified Modeling Language", version 2.5.1 (formal/17-12-05, `omg.org/spec/UML/2.5.1/PDF`); Sillito, Murphy and De Volder, FSE 2006 (author PDF `cs.ubc.ca/~murphy/papers/other/asking-answering-fse06.pdf`); Fritz and Murphy, ICSE 2010, the 78-question supplement (author PDF `cs.ubc.ca/~fritz/papers/icse10_infofrag_allQuestions.pdf`, 2 pages); Grüninger and Fox, IJCAI-95 workshop (author PDF `eil.utoronto.ca`, a scan that I read through OCR); Uschold and King, IJCAI-95 workshop (`aiai.ed.ac.uk/publications/documents/1995/95-ont-ijcai95-ont-method.pdf`); Noy and McGuinness, KSL-01-05 (`protege.stanford.edu/publications/ontology_development/ontology101.pdf`); North, "Introducing BDD" (2006, `dannorth.net/blog/introducing-bdd/`); the Cucumber Gherkin reference (`cucumber.io/docs/gherkin/reference/`). Read only as landing or summary pages, not as full text: the pages of Adzic (impactmapping.org, Manning book page), Fitzpatrick (momtestbook.com), Brandolini (eventstorming.com), Christensen et al. (HBR landing page), and the search-result summary of Suárez-Figueroa et al. (OTM 2009). Books that I could not open: Cockburn, Beyer and Holtzblatt, Klement, Ulwick, Patton, Adzic's two books, Brandolini's book, Jacobson's earlier books. Section 8 lists every claim that rests on such a source. The PDFs and OCR text are in the session scratch directory, outside this repository, and are not kept. The repository state read: [`docs/CLAUDE.md`](../CLAUDE.md), [`information-needs.md`](./information-needs.md), [`provider-entity-catalog.md`](./provider-entity-catalog.md), [`stakeholders.md`](../project/stakeholders.md), [`vision.md`](../project/vision.md), [`use-cases.md`](../architecture/use-cases.md) and [`CONTEXT.md`](../../CONTEXT.md).

Legend: **[D]** stated in the full text of the primary source I opened (page, section or table given), **[D-page]** stated on a landing or summary page of the primary source, **[S]** known only from a secondary source (named), **(inf)** my inference, **UNVERIFIED** I could not open the source. No probe ran for this file, so no claim carries [T].

Short keys: UC2 = Jacobson, Spence, Bittner 2011 (page numbers of the guide's own table of contents); UML = OMG UML 2.5.1; SMD06 = Sillito, Murphy, De Volder 2006; FM10S = the Fritz and Murphy 2010 supplement; GF95 = Grüninger and Fox 1995; UK95 = Uschold and King 1995; NM01 = Noy and McGuinness 2001; BZ14 = Begel and Zimmermann 2014; BZ12 = Buse and Zimmermann 2012 (both owned by [`information-needs.md`](./information-needs.md), which this file does not repeat).

Names used in this file: **grill** is one interview session of the Product Owner with one stakeholder of [`stakeholders.md`](../project/stakeholders.md). **Competency question** (CQ) is a question in natural language that the backend must be able to answer so that the primary actor can make a decision. **Primary actor** is the stakeholder row whose person pursues the goal of the use case. **Use case** is defined in section 1.1. **Test result**, **quality gate result**, **review state** and **agent attribution** are not terms of [`CONTEXT.md`](../../CONTEXT.md); this file uses them plainly, as [`information-needs.md`](./information-needs.md) does.

## 1. Recommendation

Proposal: the Product Owner adopts sections 1.1 to 1.6 as the working method for the next grills. Every item in section 1 is a proposal until the Product Owner accepts it.

### 1.1 What one use case is in this repository

Proposal: one use case is one goal of one primary actor at user-goal level. The primary actor completes the goal in one sitting, and a decision or a delivered result follows it. "Decide whether Change Request !412 is ready to merge" is a use case. "Query the Commits of a Change Request" is a step of the use case, and "understand the Project" is a goal above it (section 2, goal levels). One use case maps to many acceptance scenarios; each acceptance scenario is one Given/When/Then and becomes one contract test (section 5). The primary actor is always a person in a stakeholder row; an agent host or the frontend is a mechanism that serves the person (section 6, failure F5).

### 1.2 The row template

Proposal: `docs/architecture/use-cases.md` keeps one row per use case with the 17 columns below. The row is the unit of the grill output, and the columns 9 to 14 are the input of the data step (section 1.6).

| # | Column | The cell holds | Check that the Product Owner applies |
|---|---|---|---|
| 1 | ID | `UC-<role>-<n>`, role from {TUT, TM, TL, PM, AU, RES, DEMO} | The ID is unique in the file. |
| 2 | Primary actor | One stakeholder row of `stakeholders.md`. | A person, never `core`, never an agent host. |
| 3 | Goal | "<verb> <object>" the primary actor finishes in one sitting. | Ask "why?" once: the answer is a longer goal, not a decision already in this cell. Ask "how?" once: the answers are steps or screens (section 6, F1 to F3). |
| 4 | Goal level | Summary, User goal or Subfunction. | Only User goal rows become contract tests. |
| 5 | Trigger and decision | The event that starts the goal, the decision that the answer feeds, and the cost of a wrong answer. | The cell names a decision as a verb ("merge", "re-run", "grade"). |
| 6 | Scope | The system under discussion: the backend alone, or the backend plus one named consumer (the `mcp` mount, the IntelliJ plugin). | One consumer at most. |
| 7 | Precondition | The state of the Project at the start, in glossary terms (Source state, As-of time). | Every term is in `CONTEXT.md`. |
| 8 | Success guarantee | The observable result, with its threshold. | A reader can run it as a test. |
| 9 | Competency questions | CQ1 to CQn: the questions the primary actor asks, in the actor's words, each ending in "?". | Each CQ has at least one concrete example answer in column 15. |
| 10 | Entities and Links | The entities and Links the answer reads. | Each noun is a `CONTEXT.md` term or is marked "not a glossary term". |
| 11 | Attributes | The attributes of each entity that the answer shows or filters on. | Each attribute appears in at least one CQ or scenario. |
| 12 | Time dimension | Current state, or Facts history with a window (for example the last 90 days), or both. | A number of days, runs or an As-of time, never "recent". |
| 13 | Source kinds and Providers | VCS, ITS, CI or QA, with the Provider for each. | Every Provider is named in `vision.md` goal G1, G16 or G18, or marked Undecided. |
| 14 | Freshness | The maximum age of the As-of time, in minutes, when the primary actor asks. | A number, or "Undecided: <trigger>". |
| 15 | Acceptance scenarios | At least one success scenario and one extension, each as Given/When/Then with real values. | The primary actor confirmed the wording by reading the scenario back. |
| 16 | Status | Proposed, Grilled (role, date), or Settled (section 1.5). | The status matches the checklist of section 1.5. |
| 17 | Evidence | The incident the stakeholder told (critical incident, section 3), or the question ID in `information-needs.md` or FM10S. | Not "stakeholder said so" without an incident. |

### 1.3 Worked example row

Proposal: the Technical lead use case below uses invented but concrete values (Project "Shop", Change Request !412) to show how each cell reads. The cells that cite goals G16 and G17 inherit the Proposal status of those goals in [`vision.md`](../project/vision.md).

| Column | Cell of UC-TL-1 |
|---|---|
| 1 ID | UC-TL-1 |
| 2 Primary actor | Technical lead |
| 3 Goal | Decide whether Change Request !412 is ready to merge. |
| 4 Goal level | User goal |
| 5 Trigger and decision | The CI Source reports a finished Pipeline Run for the head Commit of !412, or a colleague asks for a merge. The Technical lead merges, asks for changes or waits. A wrong "merge" lets a red or flaky Pipeline Run into the target Ref; a wrong "wait" blocks a colleague for at least one working day (Undecided: the cost needs the incident of the grill). |
| 6 Scope | The backend plus the IntelliJ plugin (goal G14). |
| 7 Precondition | The Project "Shop" has one VCS Source, one ITS Source and one CI Source at one GitLab Provider instance; each Source has the Source state Indexed. |
| 8 Success guarantee | The answer lists, for !412: its Commits, the outcome of every attempt of every Pipeline Run of the head Commit, each failed test, the Issues linked to !412 with their Current state, whether !412 conflicts with its target Ref, and the As-of time of every Source it read. The answer names the Facts it rests on (goal G10). |
| 9 Competency questions | CQ1 Which Commits does !412 contain, and which Account authored each? CQ2 Which Pipeline Runs ran for the head Commit `a1b2c3d` of !412, and what did each attempt of each Pipeline Run report? CQ3 Which tests failed in the red attempt, and did the same test pass in another attempt on `a1b2c3d`? CQ4 Which Issues does !412 close or mention, and what is the Current state of each? CQ5 Does !412 conflict with its target Ref `main` now? CQ6 Proposal: what is the quality gate result of `a1b2c3d`? |
| 10 Entities and Links | Change Request, Commit, Account, Pipeline Run, Issue, Ref; Links Change Request to Commit, Commit to Pipeline Run, Change Request to Issue; not glossary terms: test result (goal G17), quality gate result (goal G16). |
| 11 Attributes | Change Request: number 412, state, source Ref, target Ref, head Commit hash. Commit: hash, author Account, committed-at. Pipeline Run: id, Commit hash, attempt number, outcome (passed or failed), started-at, finished-at. Test result: test name, outcome, duration in ms, failure message. Issue: number, Current state. Quality gate result: status, analysis time. |
| 12 Time dimension | Current state for !412, its Issues and the conflict check. Facts history for Pipeline Run attempts of the head Commit (all attempts) and, for the flaky check of CQ3, the outcomes of the test over the last 90 days (Proposal: 90 days; Undecided: the window, the trigger is the incident of the grill). |
| 13 Source kinds and Providers | VCS and ITS and CI at GitLab (goals G1, G17); QA at Sonar for CQ6 (goal G16, Proposal). |
| 14 Freshness | Proposal: the As-of time of the CI Source is at most 10 minutes older than the question, because the trigger is a finished Pipeline Run. Undecided: how a consumer gets that freshness while non-goal N9 holds; the deferred decision "Freshness of the data for operative roles" in [`roadmap.md`](../project/roadmap.md) settles it. |
| 15 Acceptance scenarios | S1 (success): Given Project "Shop" with the As-of time of the CI Source 2026-11-19T08:55Z, Change Request !412 with head Commit `a1b2c3d`, and Pipeline Run 9031 whose attempt 1 failed the test `OrderServiceTest.rejectsEmptyCart` and whose attempt 2 passed the same test, When the Technical lead asks for the merge readiness of !412 at 2026-11-19T09:00Z, Then the answer lists Pipeline Run 9031 with attempt 1 failed and attempt 2 passed, marks `OrderServiceTest.rejectsEmptyCart` as failed and passed on `a1b2c3d`, names the As-of time 2026-11-19T08:55Z, and names the Facts. S2 (extension, stale data): Given the same Project with the As-of time of the CI Source 2026-11-19T08:40Z, When the Technical lead asks at 2026-11-19T09:00Z, Then the answer states "CI data is 20 minutes old" with the As-of time. S3 (extension, not indexed): Given head Commit `a1b2c3d` that no VCS Source of the Project holds, When the Technical lead asks, Then the answer states "not indexed" with the As-of time of the VCS Source and lists no Pipeline Run. |
| 16 Status | Proposed (talk with JG, 2026-11; not yet grilled in this format). |
| 17 Evidence | `vision.md` Vision ("whether a Change Request is ready to merge"); [`information-needs.md`](./information-needs.md) section 9, rows D2, D4 and D5. |

### 1.4 The session procedure, 60 minutes per stakeholder

Proposal: one grill takes 60 minutes with one stakeholder and one note-taker. The Product Owner asks, and the note-taker writes the goal cards (step 4) and the rows (step 8). The step order follows goal-first interviewing: context, a past incident, then goals, then detail (section 3).

| Step | Minutes | Purpose | Questions to ask (specific, goal-first, open) |
|---|---|---|---|
| 0 | before | Prepare the stakeholder row, the 3 candidate goals from `vision.md` and the 5 closest questions of FM10S or BZ14 (section 4). | None. The Product Owner never opens with the candidates. |
| 1 | 3 | Frame the scope. | "We design what the backend and its consumers can answer, not screens. I ask about your work, not about features." |
| 2 | 5 | Learn the stakeholder's context and stakes. | "Which decisions about the Project do you make in a normal week?" "Which systems do you open before you decide?" "What happens when you decide wrong?" |
| 3 | 10 | Collect one concrete past incident (critical incident technique). | "Tell me about the last time you decided whether a Change Request was ready to merge. What happened first?" "What did you look at, in which system, in which order?" "What did you not find, and what did you do instead?" "How long did it take, in minutes?" |
| 4 | 10 | Brainstorm goals without filtering. | "What else do you do with the data of the Project that we did not talk about?" "Which question do you wish you could ask and cannot today?" The note-taker writes each answer as a verb and an object on one card. |
| 5 | 5 | Sort the cards to user-goal level. | For each card: "Why do you do this?" (moves up) and "How do you do it?" (moves down). Merge cards with the same decision; split cards with two decisions. |
| 6 | 15 | Detail the top 3 goals, in the order of the stakeholder's own ranking. | "What starts it?" "What do you decide at the end?" "Which questions do you ask the data on the way?" "What would a wrong answer cost you?" "How old may the data be?" "Show me a real example with the real numbers." "What goes wrong on the way, and what do you do then?" |
| 7 | 5 | Read each success scenario back and run the settled check (section 1.5). | "Is this what happened, with these values?" "What is missing from this answer for you to act on it?" |
| 8 | 7 | Fill one row per goal (section 1.2) and park the rest. | The Product Owner dictates; the stakeholder corrects. Cards that are not user goals stay in the "parked" list with the reason. |

### 1.5 Definition of settled

Proposal: the Product Owner marks a use case Settled when all six conditions hold, and marks a stakeholder Settled when the last two prompts of step 4 ("what else", "which question can you not ask today") produce no new goal at user-goal level and every goal card is a Settled row or a parked card with a reason.

1. The goal passes the checks of column 3 and the goal level is User goal.
2. The stakeholder told one concrete past incident or named one concrete next occurrence for the goal, with real values (column 17).
3. At least one success scenario and one extension exist as Given/When/Then with real values, and the stakeholder confirmed them by reading them back.
4. Every CQ names its entities, Links and attributes (columns 10 and 11), or carries "Undecided:" with the trigger that settles it.
5. Freshness (column 14) and the time dimension (column 12) hold a number or "Undecided:" with the trigger.
6. A last prompt, "what else do you check before you decide?", produced no new CQ in the last 2 minutes of step 6 (saturation test, inf: SMD06 uses grounded theory, which stops when new data adds no new category; SMD06 section 1 names the method).

### 1.6 After the grill: from use cases to required data

Proposal: the Product Owner rolls the columns 9 to 14 of all rows up into one table `docs/architecture/data-needs.md` (to create), then compares the table with [`CONTEXT.md`](../../CONTEXT.md) and with [`provider-entity-catalog.md`](./provider-entity-catalog.md). The rule behind the comparison is the two-way trace of GF95 (section 7).

1. **Underline the terms.** In each CQ, the note-taker underlines each noun (candidate entity), each verb or preposition between two nouns (candidate relation or Link) and each "of" phrase or adjective (candidate attribute). The list is the pre-glossary of the ORSD (section 7, [S]).
2. **One row per element.** The table has one row per entity, Link or attribute, with the columns: element, kind, UC and CQ IDs that need it, read as (Current state, Facts history), Source kinds and Providers, freshness (the smallest value of all rows that need it), status in `CONTEXT.md`, status in `provider-entity-catalog.md`, verdict.
3. **Classify the status in `CONTEXT.md`:** Defined (a glossary term), Used plainly (the term appears with a "not a glossary term" note, as test result does in `information-needs.md`), or Missing.
4. **Classify the status in the catalog:** the row of section 4 ("Mapping to Binocular's model") that names the element, or "core entity, not in the catalog" for Commit, Issue, Change Request, Note and Pipeline Run.
5. **Verdict.** Covered: Defined and the Provider supplies it. Term gap: Used plainly or Missing. Provider gap: no Provider API in the catalog or in the Provider docs supplies the attribute. Time gap: a CQ needs Facts history and the element is only a Current state, or the other way round. Freshness gap: the smallest freshness is below what the Source kind can deliver under non-goal N9. Candidate to cut: the element is in `CONTEXT.md` or in the catalog and no CQ needs it.
6. **Settle the gaps.** Each gap becomes a backlog item or a decision with a trigger. No gap closes by guess (rule 9 of `docs/CLAUDE.md`).

Example rows (illustrations; the UC IDs other than UC-TL-1 do not exist yet):

| Element | Kind | Needed by | Read as | Source kinds | Freshness | Status in `CONTEXT.md` | Status in the catalog | Verdict |
|---|---|---|---|---|---|---|---|---|
| Link Change Request to Commit | Link | UC-TL-1 CQ1 | Current state | VCS, ITS | 10 min | Defined (Link, Change Request, Commit) | core entity, not in the catalog | Covered, provided the Providers report the Link (verify in the data-model step) |
| Test result per attempt (test name, outcome, duration) | Entity | UC-TL-1 CQ3 | Facts history over 90 days | CI | 10 min | Used plainly (goal G17 is a Proposal) | not in the catalog (CI-adjacent extras in section 1.5 cover artifacts only; UNVERIFIED) | Term gap and Provider gap |
| Review state of a Change Request | Attribute | a future UC-TL-2 "choose the next reviewer" | Current state | ITS | 10 min | Missing ([`information-needs.md`](./information-needs.md) section 11, gap 2) | not in the catalog | Term gap |
| Milestone | Entity | a future UC-PM-1 "decide whether to move scope out of a milestone" | Facts history | ITS | 1,440 min (a day) | Missing | section 1.2 and section 4: "Probably NEW first-class" | Term gap, candidate for the data model |

## 2. Evidence: use-case definitions and goal levels

| # | Claim | Source and place | Evidence |
|---|---|---|---|
| E1 | "A use case is all the ways of using a system to achieve a particular goal for a particular user." The set of all use cases "gives you all of the useful ways to use the system". | UC2 p. 4, section "What is Use-Case 2.0?" | [D] |
| E2 | A UML UseCase "specifies a set of actions performed by its subjects, which yields an observable result that is of value for one or more Actors or other stakeholders of each subject". | UML section 18.2.5.1, p. 649 | [D] |
| E3 | The narrative has a basic flow (the simplest way to achieve the goal) and alternative flows (other ways, and what can go wrong). The guide advises to "concentrate on the Basic Flow" first and to complete the alternative flows later. | UC2 principle 1, p. 5, Figure 2 and the text under it | [D] |
| E4 | A use-case slice is one story: "defined by part of the use-case narrative and one or more of the accompanying test cases". "A set of test cases accompanies each use-case narrative to complete the use case's description. The test cases are the most important part of a use case's description, more important even than the use-case narrative." | UC2 principle 1, p. 5 and principle 4, p. 8 | [D] |
| E5 | Supporting information "captures the definitions of the terms used in the use-case model"; it "focuses on concepts and terms that need to be understood by everyone involved in the work, and in particular those terms referenced by the use cases". The guide lists a glossary of terms as part of it. | UC2 "Supporting Information", p. 42, and "Glossary of Terms", p. 51 | [D] |
| E6 | Cockburn defines the goal levels summary, user goal and sub-function. A user-level goal "represents a user task or elementary business process" and passes the test "does your job performance depend on how many of these you do in a day"; "log in to system" fails the test, "create new device" passes. The levels carry the icons cloud and kite (summary), sea level (user goal) and fish (sub-function); a rule of thumb moves up by asking "why is the actor doing this?" and down by asking "how is the actor going to do this?". | Digest of "Structuring use cases with goals" that a reader wrote and that Cockburn hosts at `alistair.cockburn.us` (archived 2016, "Use case fundamentals"); the icon table and the why/how rule come from a secondary academic paper that quotes Cockburn (2001), found in a web search | [S]; the digest is not Cockburn's own text, and Cockburn's book "Writing Effective Use Cases" (Addison-Wesley, 2001) was not opened. Not verified against the primary source. |
| E7 | The same digest lists the elements: primary actor ("the actor(s) using the system to achieve a goal"), secondary actors, scenarios that reach the goal and scenarios that "fall short of the goal" (failures), and says use cases "do not specify user interface design; they specify the intent, not the action". | Same digest | [S], not verified against the primary source |
| E8 | The elements "stakeholders and interests", "preconditions", "success guarantees", "main success scenario" and "extensions" are the template of Cockburn's book. | Cockburn 2001 (not opened); my knowledge of the template | UNVERIFIED. Columns 5, 7, 8 and 15 of section 1.2 reproduce these elements in one row; the mapping is my inference. |

Reading (inf): UC2 and UML agree on the core of the definition (a goal of a person, an observable result of value). UC2 adds the part that matters for contract tests: the test cases define what "done" means (E4), so the acceptance scenarios of column 15 are part of the use case, not an appendix. Cockburn's levels give the checks of column 3; because the evidence for them is secondary, the Product Owner opens the book before the checks become a CI rule.

## 3. Evidence: elicitation techniques and their fit

The setting: 3 to 7 reachable expert stakeholders, one at a time, no market to survey, a backend without a user interface, and a result that must be precise enough for contract tests and data-model requirements.

| # | Technique | What the primary source says | Fit | Why |
|---|---|---|---|---|
| T1 | Goal-first interviewing (Cockburn: ask for the goal, then the steps) | The digest of E6 and E7 states that use cases are goals made of scenarios and that the level moves by why/how questions [S]. | Fits: step 5 and step 6 | The goal is the unit of the row. The technique costs no preparation. |
| T2 | Critical incident technique, Flanagan, "The critical incident technique", Psychological Bulletin 51(4), 327 to 358, 1954, DOI 10.1037/h0061470 | Procedure to collect direct reports of observed behaviour in concrete incidents, which the stakeholder recalls from the past. I opened only the DOI landing, which returned HTTP 403, so the definition of an incident and the procedure steps are UNVERIFIED. | Fits: step 3 | A past incident yields real values, order of lookups and missing information; it replaces "what would you like". SMD06 and FM10 collected their questions from real tasks of developers (section 4 of this file), which is the same logic (inf). |
| T3 | Contextual inquiry, Beyer and Holtzblatt, "Contextual Design" (Morgan Kaufmann, 1998) | Four principles: context, partnership, interpretation, focus ([S]: web-search summaries of course notes; book not opened). | Fits as a variant of step 3 | Ask the Technical lead to show one real merge decision in the IDE and the GitLab pages, 20 minutes. It finds the clicks and the missing data that a told incident hides. Costs a workplace visit; use it for the Technical lead, not for every stakeholder. |
| T4 | Jobs-to-be-done interview, Christensen et al., "Know Your Customers' Jobs to Be Done", HBR, September 2016; Klement, "When Coffee and Kale Compete" (2016); Ulwick, "Outcome-Driven Innovation" | I read only the HBR landing summary, which says firms know more about customers than ever "but their innovation processes remain hit-or-miss" [D-page]. Klement and Ulwick were not opened. | Partly fits | A "job" equals a goal of column 3, and the interview about the last time the job arose equals T2. The method's centre, why customers switch products, does not apply: Binocular's stakeholders do not buy it. Use the vocabulary, skip the switch timeline. |
| T5 | The Mom Test, Fitzpatrick (2013) | The site describes the book as a handbook to get "more learning" from customer conversations and to avoid biased feedback [D-page]. The three rules (talk about their life, not your idea; ask about specifics in the past, not opinions about the future; listen more than talk) are the book's advice as I know it, not verified against the primary source. | Fits as a rule for the Product Owner's questions | Do not ask "would you use a flaky-test dashboard?". Ask "when did a flaky test last cost you time, and how much?". The existing talks with JG already contain opinions of the form "I think we need X"; step 3 converts them to incidents. |
| T6 | Story mapping, Patton, "User Story Mapping" (O'Reilly, 2014) | The article page `jpattonassociates.com/the-new-user-story-backlog-is-a-map/` returned HTTP 404; not read. | Already in use | [`story-map.md`](../project/story-map.md) holds the backbone of activities (A1 to A7). A use case is one level under an activity (inf). Story mapping organises results; it does not elicit them. |
| T7 | Impact mapping, Adzic (2012) | The site calls it "a strategic planning technique" that "prevents organisations from getting lost while building products and delivering projects" [D-page]. The four levels (goal, actors, impacts, deliverables) are from the book, not verified. | Does not fit this step | It fixes which deliverable serves a business goal; the Product Owner holds that goal already ([`vision.md`](../project/vision.md)). Use it only when MB asks "why this feature". |
| T8 | Event storming, Brandolini | The site calls it "a flexible workshop format for collaborative exploration of complex business domains" [D-page]. The orange-sticky-note convention for domain events is from the book, not verified. | Fits the data step, not the use-case step | Binocular stores Facts, which are past-tense statements ([`CONTEXT.md`](../../CONTEXT.md), Fact); a workshop that lists the events of a merge decision (Commit pushed, Pipeline Run finished, review given) names the Facts that a use case reads. Needs several stakeholders in a room; the grills are one at a time, so run it once with JG after the first three grills (inf). |

## 4. Evidence: information needs in software engineering, and what is new beyond `information-needs.md`

[`information-needs.md`](./information-needs.md) owns BZ14 (145 questions, 12 categories, Table 2 to 4), BZ12 (decision types), KDV07, SMD06 in summary, FM10 in summary and PA18. This section adds only what that file lacks: the question-type scheme to prompt a stakeholder, and the grouping of the FM10 supplement.

| # | Source | Method | Question types extracted | Use in the grill |
|---|---|---|---|---|
| Q1 | SMD06, FSE 2006, DOI 10.1145/1181775.1181779 | Two studies with observed programmers (grounded theory, section 1); 44 question types in 4 categories | Section 4 names the categories: 4.1 finding initial focus points, 4.2 building on those points, 4.3 understanding a subgraph, 4.4 questions over groups of subgraphs [D]. Every question concerns source code at one revision (also stated in `information-needs.md`, row L2). | Provides the progression "find, expand, understand, relate" as a prompt order (inf). The questions themselves target code navigation, which section 9 row D19 of `information-needs.md` rates as less pressing for Binocular. |
| Q2 | FM10S, supplement of Fritz and Murphy, ICSE 2010, DOI 10.1145/1806799.1806828 | 11 interviewed developers, 78 questions, each tagged with an operator ("id" = join by identifier, "t" = join by text) and the artifact kinds the answer needs (source code, change sets, teams, work items, test cases, comments, stack traces, web or wiki) [D] FM10S Table 1 | Seven groups, by FM10S numbering: who is working on what, 12 questions (1 to 12); changes to the code, 35 (13 to 47); work item progress, 11 (48 to 58); broken builds, 5 (59 to 63); test cases, 4 (64 to 67); references on the web, 5 (68 to 72); other, 6 (73 to 78) [D]. | Each question names the artifact kinds that it joins. A CQ that joins two kinds is the kind that a live Provider read does not answer and that Binocular stores. The FM10S numbers differ from the numbers that `information-needs.md` cites from Table 1 of the paper (for example "5" there, "6" here); use the question text, not the number, when you cite across the two files. |
| Q3 | BZ14 and BZ12 | See `information-needs.md` sections 1 and 2 | BZ12 decision types: targeting testing, targeting refactoring, release planning, understanding customers, judging stability, targeting training, targeting inspection. About 89 % of the decision scenarios concern the past or present. | Provides the decision verbs for column 5. |

Proposal: the grill uses eight question types as prompts in step 4, built from the groups of Q1 to Q3 (inf). The note-taker writes the type of each CQ next to it, so the roll-up of section 1.6 sees which types the use cases cover.

| Type | Prompt for the stakeholder | Origin of the type |
|---|---|---|
| WHO | "Whom do you ask about this code, this Issue or this build?" | FM10S group "who is working on what"; the `information-needs.md` rows D8, D9 |
| WHAT-CHANGED | "What changed between these two points, and since when?" | FM10S group "changes to the code" |
| WHY | "Why was this change made, and by whose request?" | FM10S question 14 (text: "Why were they [these changes] introduced?"); KDV07 in `information-needs.md` |
| PROGRESS | "How far is this work, and is anything blocking it?" | FM10S group "work item progress" |
| CAUSE | "What made this build or test fail?" | FM10S groups "broken builds" and "test cases" |
| IMPACT | "What does this change touch, and who or what depends on it?" | SMD06 category 4.3 for code; BZ14 Q40 in `information-needs.md` for tests |
| TREND | "How has this measure moved over the last N weeks?" | BZ12 (analytics over time), BZ14 category "Evaluating Quality" |
| JUDGE | "Is this good enough to ship, merge or grade?" | BZ14 Q50, Q42, Q60; the `information-needs.md` rows D1, D2, D12 |

Reading (inf): FM10S has no row about trends or judgements, because its 11 developers asked about their own task; BZ14 and BZ12 have them, because their respondents include managers. The two types TREND and JUDGE are therefore the prompts that matter most for the Project manager and the Tutor.

## 5. Evidence: testability

| # | Claim | Source and place | Evidence |
|---|---|---|---|
| S1 | Behaviour-driven development describes acceptance criteria as scenarios: "Given some initial context (the givens), When an event occurs, Then ensure some outcomes." North used the story template "As a [X] I want [Y] so that [Z]", where Z is the value of the feature, "to force you to identify the value of delivering a story when you first define it". | North, "Introducing BDD", 2006, `dannorth.net/blog/introducing-bdd/` | [D] |
| S2 | Gherkin: "`Given` steps are used to describe the initial context of the system", "`When` steps ... describe an event, or an action", "`Then` steps ... describe an expected outcome, or result". A scenario "is a concrete example that illustrates a business rule". The reference does not state a rule of one `When` per scenario. | Cucumber, "Reference", Gherkin | [D] |
| S3 | A test case "defines a set of test inputs and expected results for the purpose of evaluating whether or not a system works correctly", and test cases "allow tests to be specified before implementation starts". The tester "must be presented with a slice of requirements to test, one with a clear beginning and end". | UC2 "Test Case", p. 44 | [D] |
| S4 | Adzic describes Specification by Example as a "collaborative method for specifying requirements and tests", with seven patterns and living documentation. | Adzic, "Specification by Example" (Manning, 2011), publisher page | [D-page]; the patterns (key examples, executable specifications) were not read. |

Reading (inf): the row template maps to the sources as follows. Column 7 (precondition) plus the first sentence of a scenario is the Given; the trigger of column 5 is the When; column 8 (success guarantee) is the Then. One scenario with concrete values equals one test case (S3) and one contract test. The extensions of column 15 (stale data, not indexed) are the alternative flows (E3). The values in the worked example are real timestamps and names, because S2 calls a scenario a "concrete example" and `docs/CLAUDE.md` rule 8 demands the same.

Proposal: the settled check of section 1.5 requires the stakeholder to read the scenario back. The only evidence in the sources for "stop asking" is the saturation idea of grounded theory (SMD06 section 1 names the method); I found no primary source with a number of interviews or minutes, so the 2-minute and "no new goal" thresholds of section 1.5 are my proposals.

## 6. Failure modes and how to detect them

| # | Failure | Symptom | Detection test | Repair |
|---|---|---|---|---|
| F1 | The "use case" is a UI step. | The goal contains "click", "open the page", "filter", "select" or a widget noun. | Search the goal for UI nouns. Ask "why?": the answer is the real goal. | Replace by the decision that the click serves (E7: use cases "specify the intent, not the action", [S]). |
| F2 | The goal level is too low (a fish). | "Query the Commits of a Change Request." No decision follows; the stakeholder does not count the goal per day. | The "how many a day" test of E6 [S]; or the goal appears as a step in the success scenario of another row. | Merge into the user goal that uses it; keep as a CQ. |
| F3 | The goal level is too high (a kite). | "Understand the Project", "have transparency". No single success scenario exists. | Try to write the Then of one scenario. If three different outputs fit, the goal is a summary. | Split into the user goals that the stakeholder names in step 5. |
| F4 | A solution leaks into the goal. | "The dashboard shows a red badge." "The MCP tool returns JSON." | The cell names a consumer, widget or format instead of a decision and an observable result. | Rewrite as "decide whether ..." and state the observable result in column 8. The consumer belongs in column 6 only. |
| F5 | The primary actor is a system. | "The Indexer fetches the Pipeline Runs." "The agent host calls the query." | Column 2 is not a row of the stakeholder table, or is "Operator" for a goal that already sits in `use-cases.md` as an inbound port. | Name the person behind the system (the Agent user, the Technical lead). Operator goals stay in the existing table of `use-cases.md`. |
| F6 | The row polls opinions. | "The Technical lead wants an overview." "Nobody wants another dashboard" without an incident. | Column 17 holds no incident and no `information-needs.md` ID. | Return to step 3 and collect an incident (T2, T5). |
| F7 | Vague words hide values. | "fast", "recent", "many", "up to date". | Search the row for the words of rule 4 of `docs/CLAUDE.md`. | Replace by a number or by "Undecided:" with the trigger. |
| F8 | The row needs no data. | Column 9 is empty or its questions need no Source kind. | A CQ with no entity or Link in column 10. | Move the goal out of the backend's scope (for example customer telemetry, `information-needs.md` row D20). |
| F9 | Two roles share one goal at two abstractions. | The Technical lead and the Project manager both "decide whether the release is good enough". | Two rows with the same CQs and different thresholds. | Write two rows with different goals and thresholds, and put the shared CQs in one row that the other cites by ID (rule 2 of `docs/CLAUDE.md`). |
| F10 | The scenario has no value that fails. | Success scenario only; no extension; values like "N Commits". | Column 15 has fewer than 2 scenarios, or a placeholder. | Add the extension from the question "what goes wrong on the way?" (step 6) with real values. |

The detection tests are my proposals (inf). The failure descriptions F1 to F3 correspond to the goal-level rules of Cockburn, which I know only through E6 and E7 [S].

## 7. Evidence: from use cases to the data model and knowledge graph

| # | Claim | Source and place | Evidence |
|---|---|---|---|
| D1 | Competency questions are the requirements of an ontology: "requirements that are in the form of questions that an ontology must be able to answer." They are "informal" until stated in the ontology's language. The method has four steps: competency questions, terminology (objects, attributes, relations), axioms, and a competency test. | GF95 section 1 and section 3 | [D] |
| D2 | The trace runs both ways: "for every object, attribute, relation, and axiom in the proposed ontology ... there must first be an informal competency question", and "for every informal competency question, there must be objects, attributes, or relations in the proposed ontology ... which are intuitively required to answer the question". | GF95 section 3 and section 4 | [D] |
| D3 | Competency questions should be "stratified", higher questions using the answers of lower ones. "It is not a well-designed ontology if all competency questions have the form of simple lookup queries." Competency questions "do not generate ontological commitments; rather, they are used to evaluate the ontological commitments that have been made." | GF95 section 3 | [D] |
| D4 | Competency questions are a way "to determine the scope of the ontology"; they are "the litmus test later" and "just a sketch" that "does not need to be exhaustive". Step 3 lists the terms; steps 4 and 5 define the classes and the properties from them. | NM01 section 3, Step 1 and Steps 3 to 4 | [D] |
| D5 | Caution: Uschold and King found competency questions "too specific to guide the early development" when "no detailed scenarios for end applications had been prepared", and wrote that it "may not be possible or useful to set out detailed competency questions before the main content and structure of the ontology is developed". They began with a brainstorming session "to produce all potentially relevant terms and phrases". | UK95 sections on purpose, scoping and the conclusion | [D] |
| D6 | The Ontology Requirements Specification Document (ORSD) of the NeOn methodology has the parts purpose, scope, implementation language, intended end users, intended uses, and requirements; the functional requirements are competency questions with their answers, and an optional pre-glossary holds the terms of the questions, the terms of the answers, and objects. | Suárez-Figueroa, Gómez-Pérez, Villazón-Terrazas, "How to Write and Use the Ontology Requirements Specification Document", OTM 2009, LNCS 5871, pp. 966 to 982, DOI 10.1007/978-3-642-05151-7_16 | [S]: a search-result summary; the paper was not opened (Springer redirected to a login). Not verified against the primary source. |
| D7 | Use-Case 2.0 keeps the terms that the use cases reference in "supporting information" with a glossary, and allows domain models there. It names no method to derive entities from a use case. | UC2 pp. 42 and 51 (E5) | [D] |
| D8 | Noun and verb analysis of informal descriptions (Abbott 1983; Booch 1986) and the analysis classes of Jacobson (entity, boundary, control) derive classes from use cases. | Abbott, CACM 26(11), 1983; Jacobson, Booch, Rumbaugh, "The Unified Software Development Process", 1999 | UNVERIFIED: not opened. Section 1.6 step 1 uses the noun and verb idea without relying on these sources. |
| D9 | Event storming lists domain events on a timeline before it names the entities that own them. | eventstorming.com (landing page only) | [D-page] for the format; the event-first order is from the book, UNVERIFIED. |

Reading (inf):

- D1 to D4 give the procedure of section 1.6: the CQ is the requirement, and the table of elements is the terminology. D2 gives the two checks that the gap table runs: a CQ with no element is a gap, and an element with no CQ is a candidate to cut. The second check protects the Product Owner from storing everything a Provider offers, which `provider-entity-catalog.md` lists in the 7 groups of its section 1.
- D3 matters for the template: CQ1 and CQ2 of UC-TL-1 are lookups, CQ3 builds on CQ2 (a flaky test needs the attempts of a Pipeline Run), CQ5 builds on Commits and Refs. A row whose CQs are all lookups hides the derived values that goals G12, G16 and G17 add.
- D5 explains the order of the grill: scenarios and incidents first (steps 3 to 6), CQs second. The CQ is a sketch (D4), refined when the data model is drawn.
- Cockburn's treatment of data in use cases (a "technology and data variations" slot in the template, as I remember it) was not verified, and Cockburn keeps data formats outside the use-case text (inf, UNVERIFIED). Columns 10 to 14 hold the data needs inside the row to keep one place per use case; this is my choice, not a rule of the sources.

## 8. Not verified

1. Cockburn, "Writing Effective Use Cases" (2001): goal levels with sea, kite and fish, stakeholders and interests, preconditions, success guarantees, main success scenario, extensions, data variations. E6 and E7 rest on a reader's digest hosted at `alistair.cockburn.us` and on a secondary paper; E8 on memory. The icon assignment (kite for white-box summary, fish for sub-function) is from the secondary paper.
2. Flanagan 1954: the DOI landing returned HTTP 403; the definition of an incident and the procedure are not read.
3. Beyer and Holtzblatt 1998: the four principles come from web-search summaries of course notes.
4. Klement, Ulwick, Christensen et al. 2016 (body text): not read.
5. Fitzpatrick, "The Mom Test": the three rules are the book's advice from my memory; the site confirms the book's purpose only.
6. Patton, "User Story Mapping": the article page returned HTTP 404; no text read.
7. Adzic, "Impact Mapping" and "Specification by Example": landing pages only.
8. Brandolini, "Introducing EventStorming": landing page only.
9. Suárez-Figueroa et al., OTM 2009 (the ORSD): search-result summary only.
10. Abbott 1983, Booch 1986, Jacobson et al. 1999 (analysis classes): not opened.
11. BZ14, BZ12, KDV07, PA18: this file did not re-open them; the numbers come from [`information-needs.md`](./information-needs.md), which marks its own evidence per row.
12. Fritz and Murphy, ICSE 2010, main paper: only the abstract (via dblp and a search summary: 11 developers, 78 questions) and the 2-page supplement were read.
13. UC2 was read in a copy at a third-party host, not at `ivarjacobson.com`; the text carries the 2005 to 2011 copyright line of Ivar Jacobson International SA, and I did not compare it with another copy.
14. No source gives a number of interviews or minutes after which to stop eliciting; the 60 minutes and the thresholds of section 1.5 are proposals.

## 9. Undecided

- Undecided: whether column 3 "Goal" is checked by a script. The trigger is the first 10 rows: if two reviewers disagree on the goal level of more than 2 rows, the Product Owner adds the Cockburn tests to a CI rule after opening the book.
- Undecided: whether the 17-column row lives in `docs/architecture/use-cases.md` or in a new file `docs/project/use-case-catalog.md`. The trigger is the Product Owner's decision on where the end-user goals belong; `use-cases.md` today holds only operator and transport goals.
- Undecided: whether the Product Owner runs the contextual-inquiry variant (T3) with the Technical lead. The trigger is the first grill: if the told incident of step 3 yields fewer than 3 lookups, the Product Owner asks to be shown one real decision.
- Undecided: whether one event-storming workshop (T8) names the Facts before the data-model step. The trigger is the roll-up table of section 1.6: if more than 5 elements carry the verdict "term gap", the Product Owner runs the workshop.
- Undecided: the freshness numbers of column 14 for each role, which wait for the deferred decision "Freshness of the data for operative roles" in [`roadmap.md`](../project/roadmap.md).
- Undecided: the order of the stakeholders to grill. Proposal: the Technical lead first, because `stakeholders.md` has the most unsettled needs for that row; the Tutor second, because the Tutor is primary for v1.0 to v1.2.

## References

- Jacobson, I., Spence, I., Bittner, K. (2011). *Use-Case 2.0: The Guide to Succeeding with Use Cases*. Ivar Jacobson International. Copy: `https://businessanalystblog.squarespace.com/s/Use-Case2_0_Jan11.pdf`.
- OMG (2017). *Unified Modeling Language, version 2.5.1*, formal/17-12-05. `https://www.omg.org/spec/UML/2.5.1/PDF`, section 18.2.5.1.
- Cockburn, A. (2001). *Writing Effective Use Cases*. Addison-Wesley. Not opened. Digest: `https://web.archive.org/web/2016/http://alistair.cockburn.us/Use+case+fundamentals`.
- Flanagan, J. C. (1954). The critical incident technique. *Psychological Bulletin* 51(4), 327 to 358. DOI 10.1037/h0061470. Not opened.
- Beyer, H., Holtzblatt, K. (1998). *Contextual Design: Defining Customer-Centered Systems*. Morgan Kaufmann. Not opened.
- Christensen, C. M., Hall, T., Dillon, K., Duncan, D. S. (2016). Know your customers' "jobs to be done". *Harvard Business Review*, September 2016. `https://hbr.org/2016/09/know-your-customers-jobs-to-be-done` (landing page only).
- Fitzpatrick, R. (2013). *The Mom Test*. `https://www.momtestbook.com/` (landing page only).
- Patton, J. (2014). *User Story Mapping*. O'Reilly. Not opened.
- Adzic, G. (2012). *Impact Mapping*. Provoking Thoughts. `https://www.impactmapping.org/` (site only). Adzic, G. (2011). *Specification by Example*. Manning. `https://www.manning.com/books/specification-by-example` (publisher page only).
- Brandolini, A. *Introducing EventStorming*. `https://www.eventstorming.com/` (landing page only).
- Sillito, J., Murphy, G. C., De Volder, K. (2006). Questions programmers ask during software evolution tasks. *FSE 2006*. DOI 10.1145/1181775.1181779. `https://www.cs.ubc.ca/~murphy/papers/other/asking-answering-fse06.pdf`.
- Fritz, T., Murphy, G. C. (2010). Using information fragments to answer the questions developers ask. *ICSE 2010*, pp. 175 to 184. DOI 10.1145/1806799.1806828. Supplement: `https://www.cs.ubc.ca/~fritz/papers/icse10_infofrag_allQuestions.pdf`.
- Begel, A., Zimmermann, T. (2014). Analyze this! 145 questions for data scientists in software engineering. *ICSE 2014*. DOI 10.1145/2568225.2568233. Buse, R. P. L., Zimmermann, T. (2012). Information needs for software development analytics. *ICSE 2012*. DOI 10.1109/ICSE.2012.6227122. Both through [`information-needs.md`](./information-needs.md).
- Grüninger, M., Fox, M. S. (1995). Methodology for the design and evaluation of ontologies. *Workshop on Basic Ontological Issues in Knowledge Sharing, IJCAI-95*, Montreal. `http://www.eil.utoronto.ca/wp-content/uploads/enterprise-modelling/papers/gruninger-ijcai95.pdf` (scan, read through OCR).
- Uschold, M., King, M. (1995). Towards a methodology for building ontologies. *Workshop on Basic Ontological Issues in Knowledge Sharing, IJCAI-95*. `https://www.aiai.ed.ac.uk/publications/documents/1995/95-ont-ijcai95-ont-method.pdf`.
- Noy, N. F., McGuinness, D. L. (2001). *Ontology Development 101: A Guide to Creating Your First Ontology*. Stanford KSL-01-05. `https://protege.stanford.edu/publications/ontology_development/ontology101.pdf`.
- Suárez-Figueroa, M. C., Gómez-Pérez, A., Villazón-Terrazas, B. (2009). How to write and use the ontology requirements specification document. *OTM 2009*, LNCS 5871, pp. 966 to 982. DOI 10.1007/978-3-642-05151-7_16. Not opened.
- North, D. (2006). Introducing BDD. `https://dannorth.net/blog/introducing-bdd/`.
- Cucumber. *Gherkin reference*. `https://cucumber.io/docs/gherkin/reference/`.
