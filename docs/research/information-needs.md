# Information needs: which decisions Binocular informs in the age of AI agents

Summary (at most 15 lines):

1. The 145 questions of Begel and Zimmermann (ICSE 2014) still describe the needs of 2026; the needs that grow with AI agents are the needs about change risk, quality gates, rationale and "who did what", because agents raise the volume of Change Requests while review capacity stays human (sections 1, 4, 9).
2. The needs that shrink for Binocular are code-navigation questions (Sillito 2006), which coding agents and code-graph tools answer inside the IDE (sections 2, 9).
3. Agent-authored Change Requests are merged less often than human ones (71.37 % against 87.62 % for bug fixes) and fail CI in measurable shares, so "can I merge this?" and "why is the build red?" are more pressing decisions than in 2014 (section 4).
4. Who wrote a Commit, a person or an agent, is now an information need of its own: bot-account lookup finds only 3.3 % of the Claude Code Commits that a multi-signal detector finds (section 4).
5. Flaky tests and test run time stay laborious: developers ask for test outcomes over time and in the IDE, which needs test results per Pipeline Run attempt (goal G17) kept as history (section 5).
6. Multi-tool setups (GitLab plus a customer's Jira) are documented as a coordination burden, but no primary study found treats confidential internal trackers next to customer trackers or ticket syncing; ADR 0004 lets every Reader read every Project (section 6).
7. "If it is not integrated, it is not used" has primary support: Google's FindBugs command line had 35 users in 2014, Tricorder inside code review succeeded; Mörbauer chose not to build on Binocular because setup and collection were complex (sections 3, 7).
8. No primary source measures whether a pre-aggregated store saves tokens or errors against an agent that calls several provider MCP servers live; benchmarks show token growth with steps and success rates of at most 30.30 % on GitHub tasks (section 8). Undecided.
9. The Mörbauer diploma thesis (TU Wien 2026) is about active merge-conflict awareness, not about information needs of technical leads or project managers (section 3).
10. Gaps in the vision: agent attribution, review state of Change Requests, Jira and Links between Issues of two ITS Sources, visibility per Source, derived CI values (flakiness, test duration trend), branch divergence, and a benchmark against live MCP servers (section 11).

Researched 2026-11-17 to 2026-11-19 from primary sources: Begel and Zimmermann, ICSE 2014, DOI 10.1145/2568225.2568233 (author PDF, 12 pages) and its appendix MSR-TR-2013-84; Buse and Zimmermann, ICSE 2012, DOI 10.1109/ICSE.2012.6227122; Ko, DeLine and Venolia, ICSE 2007, DOI 10.1109/ICSE.2007.45; Sillito, Murphy and De Volder, FSE 2006, DOI 10.1145/1181775.1181779; Fritz and Murphy, ICSE 2010, DOI 10.1145/1806799.1806828; Huijgens et al., ESEC/FSE 2020, DOI 10.1145/3368089.3409717; Pascarella et al., PACMHCI 2 (CSCW) 2018, DOI 10.1145/3274404; Mörbauer, diploma thesis TU Wien 2026, DOI 10.34726/hss.2026.140094; Weiß, diploma thesis TU Wien 2022, DOI 10.34726/hss.2022.102022; Luo et al., FSE 2014, DOI 10.1145/2635868.2635920; Memon et al., ICSE-SEIP 2017, DOI 10.1109/ICSE-SEIP.2017.16; Gruber and Fraser, ICST 2022, arXiv 2203.00483; Sadowski et al., ICSE 2015, DOI 10.1109/ICSE.2015.76. Abstracts, arXiv landing pages and arXiv HTML pages for the AI-era papers named in section 4 and section 8; the vendor pages of DORA and Anthropic for vendor-reported numbers. PDFs and text extractions are in `/tmp/infoneeds`, outside this repository, and are not kept. The repository state read: `docs/project/vision.md`, `stakeholders.md`, `roadmap.md`, `story-map.md` and `CONTEXT.md` with the Product Owner's uncommitted Proposals of 2026-11 (Technical lead, Project manager, goals G16 and G17, deferred decision "Freshness of the data for operative roles").

Legend: **[D]** stated in the full text of the primary source (page, table or section given), **[D-abs]** stated in the abstract or landing page of a primary source whose full text I did not read, **[V]** reported by a vendor on the vendor's own page, without a published method, **[C]** only claimed in a secondary source, **(inf)** my inference, **UNVERIFIED** the sources are silent or I could not open the source. No probe ran for this file, so no claim carries [T].

Short keys: BZ14 = Begel and Zimmermann 2014; BZ12 = Buse and Zimmermann 2012; KDV07 = Ko, DeLine and Venolia 2007; SMD06 = Sillito, Murphy and De Volder 2006; FM10 = Fritz and Murphy 2010; HU20 = Huijgens et al. 2020; PA18 = Pascarella et al. 2018; MO26 = Mörbauer 2026; WE22 = Weiß 2022. Page numbers "PDF p. n" count the pages of the PDF file named in the reference list.

Names used in this file:

- **Software engineer** is the stakeholder "Software engineer" of [`stakeholders.md`](../project/stakeholders.md), earlier named "Team member"; **Technical lead** and **Project manager** are the proposed rows of the same file; **Tutor** is the Tutor row.
- **JG** is the BUSY colleague, technical lead of a software project, whose talks with the Product Owner in 2026-11 are the source of the Proposals about the Technical lead and the Project manager ([`vision.md`](../project/vision.md)).
- **Agent** means an autonomous coding agent that writes Commits or opens Change Requests (Codex, Devin, GitHub Copilot agent, Cursor, Claude Code), as AIDev defines the population.
- **Agentic Change Request** is a Change Request that an agent authored; the papers call it "agentic PR".
- **Test result**, **quality gate result** and **agent attribution** are not terms of [`CONTEXT.md`](../../CONTEXT.md); this file uses the words plainly. Goal G17 proposes test results, goal G16 proposes quality gate results.

## 1. Primary source 1: Begel and Zimmermann, "Analyze This! 145 Questions for Data Scientists in Software Engineering" (ICSE 2014)

### Method [D] BZ14 section 3, PDF pp. 2–4

- Survey 1 asked 1,500 randomly chosen Microsoft engineers: "Please list up to five questions you would like [a team of data scientists who specialize in studying how software is developed] to answer." 203 engineers sent 728 items (response rate 13.5 %); by discipline 36.5 % developers, 38.9 % testers, 22.7 % program managers; median experience 10 years.
- An open card sort by both authors discarded 49 cards and grouped 679 questions into 12 categories; the authors distilled 145 "descriptive questions".
- Survey 2 went to 2,500 different engineers (program managers oversampled, 1,000 against 750). 607 engineers (24.3 %) gave 16,765 ratings; each respondent rated 27.6 questions on average, each question had 115.5 ratings on average. Scale (Kano): Essential, Worthwhile, Unimportant, Unwise, I don't understand. Rating respondents: 29.3 % developers, 30.1 % testers, 40.5 % program managers.
- 435 stepwise logistic regression models (Essential, Worthwhile+, Unwise per question) found 29 significant differences between demographic groups at p < .01.
- At Microsoft, "program managers gather customer requirements, write design specifications, and manage the project schedule" (PDF p. 3). The paper has no role "technical lead"; the closest role is "Manager", a respondent with at least one direct report (PDF p. 3).

### The 12 categories [D] BZ14 Table 1, PDF p. 3

| Category | Code | Cards | Descriptive questions |
|---|---|---|---|
| Bug Measurements | BUG | 23 (3 %) | 7 |
| Development Practices | DP | 117 (16 %) | 28 |
| Development Best Practices | BEST | 65 (9 %) | 9 |
| Testing Practices | TP | 101 (14 %) | 20 |
| Evaluating Quality | EQ | 47 (6 %) | 16 |
| Services | SVC | 42 (6 %) | 8 |
| Customers and Requirements | CR | 44 (6 %) | 9 |
| Software Development Lifecycle | SL | 32 (4 %) | 7 |
| Software Development Process | PROC | 47 (6 %) | 14 |
| Productivity | PROD | 57 (8 %) | 13 |
| Teams and Collaboration | TC | 73 (10 %) | 11 |
| Reuse and Shared Components | RSC | 31 (4 %) | 3 |

### Top-ranked questions [D] BZ14 Table 2, PDF p. 8 (Essential / Worthwhile+ / Unwise; rank by Essential)

| Q | Question (exact wording) | Category | Essential | Worthwhile+ | Unwise | Essential rank |
|---|---|---|---|---|---|---|
| Q27 | How do users typically use my application? | DP | 80.0 % | 99.2 % | 0.83 % | 1 |
| Q18 | What parts of a software product are most used and/or loved by customers? | CR | 72.0 % | 98.5 % | 0.00 % | 2 |
| Q50 | How effective are the quality gates we run at checkin? | DP | 62.4 % | 96.6 % | 0.85 % | 3 |
| Q115 | How can we improve collaboration and sharing between teams? | TC | 54.5 % | 96.4 % | 0.00 % | 4 |
| Q86 | What are best key performance indicators (KPIs) for monitoring services? | SVC | 53.2 % | 93.6 % | 0.92 % | 5 |
| Q40 | What is the impact of a code change or requirements change to the project and tests? | DP | 52.1 % | 94.0 % | 0.00 % | 6 |
| Q74 | What is the impact of tools on productivity? | PROD | 50.5 % | 97.2 % | 0.92 % | 7 |
| Q84 | How do I avoid reinventing the wheel by sharing and/or searching for code? | RSC | 50.0 % | 90.9 % | 0.91 % | 8 |
| Q66 | How well does test coverage correspond to actual code usage by our customers? | EQ | 48.7 % | 92.0 % | 0.00 % | 10 |
| Q42 | What tools can help us measure and estimate the risk associated with code changes? | DP | 47.8 % | 92.2 % | 0.00 % | 11 |
| Q59 | What are effective metrics for ship quality? | EQ | 47.8 % | 96.5 % | 1.77 % | 12 |
| Q131 | Which test strategies find the most impactful bugs (e.g., assertions, in-circuit testing, A/B testing)? | TP | 44.5 % | 91.8 % | 0.91 % | 15 |
| Q1 | What is the impact and/or cost of findings bugs at a certain stage in the development cycle? | BUG | 43.1 % | 87.9 % | 2.59 % | 17 |
| Q2 | What kinds of mistakes do developers make in their software? Which ones are the most common? | BUG | 41.7 % | 98.3 % | 0.00 % | 19 |
| Q60 | How should we use metrics to help us decide when a feature is good enough to release (or poor enough to cancel)? | EQ | 41.1 % | 90.2 % | 3.57 % | 23 |
| Q3 | In what places in their software code do developers make the most mistakes? | BUG | 35.0 % | 94.0 % | 0.00 % | 41 |
| Q102 | What kinds of problems happen because there is too much software process? | PROC | 30.1 % | 92.0 % | 0.88 % | 57 |

Table 2 of BZ14 lists 24 questions; the rows above are the 17 that touch data Binocular holds or plans (inf). [D] For 140 of the 145 questions, more than 50 % of responses were Worthwhile or higher (PDF p. 7). Nine of the top 20 questions concern customers (PDF p. 7); Binocular holds no telemetry or customer data, so Q27, Q18, Q66 and Q86 stay outside every Source kind of `CONTEXT.md` (inf).

### Most opposed questions [D] BZ14 Table 3, PDF p. 8

| Q | Question (exact wording) | Unwise | Unwise rank |
|---|---|---|---|
| Q72 | Which individual measures correlate with employee productivity (e.g., employee age, tenure, engineering skills, education, promotion velocity, IQ)? | 25.5 % | 1 |
| Q71 | Which coding measures correlate with employee productivity (e.g., lines of code, time it takes to build the software, a particular tool set, pair programming, number of hours of coding per day, language)? | 22.0 % | 2 |
| Q75 | What metrics can be used to compare employees? | 21.3 % | 3 |
| Q70 | How can we measure the productivity of a Microsoft employee? | 20.9 % | 4 |
| Q6 | Is the number of bugs a good measure of developer effectiveness? | 17.2 % | 5 |

[D] "Of the questions with the most opposition in Table 3, the top five are about the fear that respondents had of being ranked and rated" (PDF p. 7).

### Which roles ranked which questions higher [D] BZ14 Table 4, PDF p. 9

| Q | Question (exact wording) | Response | Dev | Test | PM |
|---|---|---|---|---|---|
| Q5 | How many new bugs are introduced for every bug that is fixed? | Essential | 27.3 % | **41.9 %** | 12.5 % |
| Q10 | When should we migrate our code from one version of a library to the next? | Essential | **32.6 %** | 16.7 % | 5.1 % |
| Q21 | What is the tradeoff between frequency and high-quality when releasing software? | Essential | 22.9 % | **48.5 %** | 14.5 % |
| Q42 | What tools can help us measure and estimate the risk associated with code changes? | Essential | 34.5 % | **70.6 %** | 40.4 % |
| Q121 | How can we make it easier for people to find and use commonly used tools? | Essential | 27.3 % | **48.6 %** | 20.0 % |
| Q134 | Should we develop a separate test suite for servicing a product after we ship it? | Worthwhile+ | 32.4 % | **67.6 %** | **67.6 %** |

| Q | Question (exact wording) | Response | Manager | Individual contributor |
|---|---|---|---|---|
| Q29 | How much legacy code is in my codebase? | Worthwhile+ | 36.7 % | **65.2 %** |
| Q31 | When in the development cycle should we test performance? | Worthwhile+ | 63.3 % | **81.4 %** |
| Q70 | How can we measure the productivity of a Microsoft employee? | Worthwhile+ | 57.1 % | **77.3 %** |
| Q120 | What are the most commonly used tools on a software team? | Worthwhile+ | **95.8 %** | 67.8 % |

[D] Per year as a manager, the odds of rating Q69 "How does the age of code affect its quality, complexity, maintainbility, and security?" Worthwhile+ fall by 28 %; per year at the company, the odds of rating Q119 "What are the best tools and processes for sharing knowledge and task status?" Essential fall by 18 % (Table 4).

### Replication at ING, 2019 [D] HU20

- 1,002 sampled engineers, 116 responses with 336 questions, grouped into 171 descriptive questions; 21,888 ratings from 128 engineers (HU20 section 1, section 3.1).
- The top Essential question at ING is Q143 "What factors affect the performance and productivity of DevOps teams with regard to team happiness and pleasure in your work?" (68.4 %); deployment questions rank high: Q76 "How can we improve the deployment process in DevOps teams?" (56.3 %) and Q53 on the continuous delivery pipeline (56.3 %) (HU20 Table 5, PDF p. 7).
- Q46 "How do static code analysis tools such as Fortify and Sonar influence the quality of software" is Essential for 69.2 % of one professional group in Table 7 (HU20 Table 7) (UNVERIFIED which group the second block of Table 7 shows; the text extraction lost the column header).
- HU20 reports that the core problems (code, testing, quality, productivity, customer) are the same at Microsoft 2014 and ING 2019, and that "only two out of the 336 questions in the initial survey mentioned the word 'customer'" (HU20 section 4).

## 2. Lineage and follow-ups (primary sources)

| # | Source | Method | Findings that matter for Binocular |
|---|---|---|---|
| L1 | KDV07, ICSE 2007 | 17 Microsoft developers observed, 334 information-seeking instances, 21 information types; survey of 42 developers (PDF pp. 7–8) [D] | Most frequent need: "What have my coworkers been doing?" (15 of 17 participants, Figure 4). Most frequently unsatisfied needs (PDF p. 8, section 6.3): "What code caused this program state?" 61 %, "Why was the code implemented this way?" 44 %, "In what situations does this failure occur?" 41 %, "What code could have caused this behavior?" 36 %, "How have the resources I depend on changed?" 24 %, "What is the program supposed to do?" 15 %, "What have my coworkers been doing?" 14 %. Coworkers were the most frequent source, used for 13 of the 21 types and in 83 of 334 instances (section 7.1). |
| L2 | SMD06, FSE 2006 | 9 participants in a laboratory study and 16 in an industrial study; grounded theory [D] | 44 question types in 4 categories: finding focus points, building on a focus point, understanding a subgraph, questions over groups of subgraphs (section 1). Examples: "Where is this method called or type referenced?" (question 12). Every question is about source code at one revision. |
| L3 | BZ12, ICSE 2012 | Survey of 110 Microsoft professionals, 57 managers and 53 developers, 102 decision scenarios [D] | Managers rated "Data and Metrics" the most important factor of their decisions; developers rated their own experience highest (section IV). About 89 % of the scenarios concern the past or present (section V). Decision types: targeting testing, targeting refactoring, release planning, understanding customers, judging stability, targeting training, targeting inspection (section V). Managers mentioned features in about 35 % of their scenarios, "implied a mapping between features and code" (section V). Guideline: "The difficulty of interpreting data is a significant barrier to the use of analytics today" (section VII). |
| L4 | FM10, ICSE 2010 | 11 professional developers interviewed; 78 questions, 46 listed in Table 1 (PDF p. 4) [D] | The questions span "source code (SC), change sets (CHS), teams (T), work items (WI), web sites and wiki pages (WW), comments on work items (CO), exception stack traces (ST) and test cases (TC)". Examples: 1 "Who is working on what?", 5 "Who to assign a code review to? / Who has the knowledge to do the code review?", 9 "Why were they [these changes] introduced?", 14 "What has changed between two builds [and] who has changed it?", 18 "Who owns this piece of code? / Who modified it the latest?", 30 "Has progress been made on blockers (blocking work items) in your milestone?", 32 "What caused this build to break? (Which change caused the stack trace?)", 35 "Which changes caused the tests to fail and thus the build to break?". FM10 Table 1 is the closest published list to Binocular's Links across Source kinds (inf). |
| L5 | PA18, CSCW 2018 | 900 code review comments of 3 open-source projects, card sort; interviews (PDF p. 3) [D] | Seven needs: N1 Suitability of an alternative solution, N2 Correct understanding, N3 Rationale, N4 Code context, N5 Necessity, N6 Specialized expertise, N7 Splittable (PDF p. 13). "All the reviewers' information needs are replied to within a median time of seven hours" (PDF p. 3). |
| L6 | Rique et al., IEEE Access 2023 | Interviews with people in leadership positions of one organisation [D-abs] | 19 software analytics use cases for managerial decisions; "the needs of managers are not well understood" (abstract). |
| L7 | Bomström et al., IST 2023 | 6 workshops and 12 interviews at 3 Finnish companies [D-abs] | "a passive way of representing information, such as a dashboard that would disturb practitioners only when attention is needed, was preferred for daily information needs" (abstract). |

Reading of the lineage (inf): KDV07, FM10 and PA18 name the cross-artifact questions ("who", "why", "which change broke the build") that need Commits, Issues, Change Requests, Notes and Pipeline Runs joined; SMD06 names the code-structure questions that need only one revision of the code. No source in L1 to L7 studies technical leads as a separate role; BZ14 separates managers from individual contributors, BZ12 counts "lead engineers as managers" (BZ12 section IV) [D].

## 3. The TU Wien theses that used Binocular

### Mörbauer 2026: "An active conflict awareness visualization for collaborative software development" [D] MO26

What the thesis is about: active awareness of merge conflicts and branch divergence in Git, not the information needs of technical leads or project managers. The reposiTUm record is hdl 20.500.12708/227999; the thesis is a Diplomarbeit in Software Engineering/Internet Computing, advisor Thomas Grechenig, dated 2026-02-22, accepted 2026-05-07 (title page; reposiTUm metadata).

| Aspect | Content | Where |
|---|---|---|
| Research questions | RQ1 "To what extent do experts agree with the proposed benefits of active conflict awareness?"; RQ2 "How to visualize active conflict awareness?"; RQ3 "How purposeful do experts rate the benefits of the proposed visualization idea?" | section 1.2, p. 2 to 3; chapter 9, p. 87 |
| Proposed benefits | Early conflict detection; branch divergence awareness; improved merge effort prediction for planning; visibility of conflicting commit dependencies; better organization of collaborative development | section 1.2, p. 2 |
| Method | Literature research (chapter 4), concept with mock-ups (chapter 5), semi-structured interviews with 6 experts (chapter 6), iterative prototype "Actconawa" (chapter 7), scenario-based evaluation with the same 6 experts (chapter 8) | chapter 3, pp. 11–13 |
| Participants | 6 male software developers, aged 20 to 40, 4 to 10 years of experience (median 7); one also architect, one also "tech lead"; all use feature branching; all host mainly on GitLab | section 6.2.1, p. 40; section 6.2.2, pp. 42–44 |
| Interview findings | Merge conflicts in general median 4 and major conflicts (longer than 5 minutes) median 2 on a 1 (never) to 5 (regular) scale; comparing branches that merge into the same target median 2.5; an overview of conflicting files as a measure of conflict extent median 5; branch divergence overview and highlighting conflict-causing commits median 3.5 each | sections 6.2.3 to 6.2.6, pp. 45–50; section 6.3, pp. 50–51 |
| Evaluation findings | All scenarios solved; all experts agreed that conflicts were shown actively; the experts agreed "that the visualization was proactively satisfying their information need"; the code-changes feature was rated slightly useful | chapter 8, p. 74 onward; chapter 9, p. 87; chapter 10, p. 89 |
| Why the prototype is not part of Binocular | "it was decided to not include the prototype in binocular": the many visualizations "could have distorted any impression of an active visualization"; "The collection of the project information from Git and other sources ... added lot of complexity and was time-consuming"; maintenance and refactoring were ongoing; "Setting up the application and get everything running was rather complicated since information was sourced from various sources like CI and GitHub" | section 7.1, pp. 53–54 |
| Threats named by the author | 6 volunteers, no non-male participant, interviews in German with an English questionnaire, coarse 1-to-5 scale | sections 6.4, 8.3 |

Contribution to this research (inf): MO26 adds two needs that the 145 questions do not name directly: "which of the active branches conflict with the reference branch now" and "how large is the pending merge", rated highest by the 6 experts. MO26 also adds evidence against the old Binocular as a platform: setup cost and collection time, which goals G8 and G13 of [`vision.md`](../project/vision.md) address.

### Weiß 2022: "A lightweight and integrated software repository mining and visualisation approach for software engineering education" [D] WE22

- 4 semi-structured interviews with staff of the undergraduate software engineering course at TU Wien: two course administrators, one course assistant, one tutor (section 4.1, section 4.2, pp. 21–41).
- Ranking by median rating (section 4.2, p. 39): 1 "Work distribution between students", 2 "Code ownership over time by each student", 3 "Large spikes in work contributions", 4 "Number of active conflicts within the source code", 5 "History of conflicts within the source code". Each insight was rated at least 4 of 5 by at least half of the participants.
- Shortcomings of Binocular named by the interviewees (p. 40): the "Issues" and "CI builds" charts "lack user information"; Wiki, documentation and time tracking are not reflected; "lines of code should not be the exclusive metric to measure productivity".
- Roles differ (p. 41): both course administrators rated large spikes 5 of 5, the tutor 3, the course assistant 1; "tutors are more concerned with the source code than course administrators or course assistants".
- Hypothesis H1 (chapter 5, p. 43): "A software repository mining and visualisation architecture for software engineering education should be integrated in the existing infrastructure (e.g. GitLab CI/CD)".

## 4. AI-era evidence

| # | Source | Kind | Finding | Evidence |
|---|---|---|---|---|
| A1 | DORA, "Impact of Generative AI in Software Development" (2025) | Vendor survey | "a 25% increase in AI adoption is associated with a 1.5% decrease in delivery throughput" and "a 7.2% decrease in delivery stability" (dora.dev, `ai/gen-ai-report/report/`) | [V] |
| A2 | DORA, "State of AI-assisted Software Development" (2025) | Vendor survey, "nearly 5,000 technology professionals" | "90% of survey respondents report using AI at work"; "30% report little or no trust in the code generated by AI"; positive relationship with throughput, but "AI adoption does continue to have a negative relationship with software delivery stability"; "AI's primary role is as an amplifier" (Google Cloud blog, dora.dev). The seven capabilities of the DORA AI Capabilities Model include "Healthy data ecosystems", "AI-accessible internal data" and "Strong version control practices" (Google Cloud blog "From adoption to impact") | [V] |
| A3 | Becker et al. (METR), arXiv 2507.09089, 2025 | Randomized controlled trial, 16 developers, 246 tasks | "allowing AI actually increases completion time by 19%"; developers estimated afterwards that AI reduced completion time by 20 % | [D-abs] |
| A4 | Hassan et al., "Towards AI-Native Software Engineering (SE 3.0)", arXiv 2410.06107 | Vision paper | SE 2.0 assistants revealed "cognitive overload on developers and inefficiencies"; proposes "intent-centric, conversation-oriented development" | [D-abs] |
| A5 | Hassan et al., "Agentic Software Engineering: Foundational Pillars and a Research Roadmap", arXiv 2509.06216 | Vision paper | A human reviews a "Merge-Readiness Pack", "a bundle of evidence" with five criteria: Functional Completeness, Sound Verification, Exemplary SE Hygiene, Clear Rationale and Communication, Full Auditability; the pack supports "progressive disclosure"; review "is no longer fully independent" because the agent assembles its own evidence (sections 4.2.4 and 7.2 of the HTML version) | [D] HTML read to character 100,000 |
| A6 | Li, Zhang, Hassan, AIDev, arXiv 2507.15003 (2025) and MSR 2026 | Dataset | arXiv v1: more than 456,000 agentic PRs, about 61,000 repositories, 47,000 developers; agents' "PRs are accepted less frequently, revealing a trust and utility gap"; "one developer submitted as many PRs in three days as they had in three years". MSR 2026 version: 932,791 agentic PRs, 116,211 repositories, curated subset of 33,596 PRs from 2,807 repositories with over 100 stars | [D-abs] |
| A7 | Domingues, Castor, Madeiral, MSR 2026 | 9,052 bug-fix PRs of 5 agents and humans | Acceptance 71.37 % (agentic) against 87.62 % (human); rejection factors: code quality, solution suitability, failure to address reviewer feedback | [D-abs] |
| A8 | Abujadallah, Arabat, Sayagh, MSR 2026 | 306 non-merged agent fixes | 46.41 % of agent fixes rejected; reasons include fixes "that do not pass the continuous integration (CI) pipelines and fail tests" | [D-abs] |
| A9 | Shah et al., MSR 2026 | 61,837 GitHub Actions runs of agentic PRs, 2,355 repositories | Success rates about 93 % (Copilot) and 94 % (Codex); "a negative correlation between AI agent contribution frequency and workflow success rate"; taxonomy of 13 categories over 3,067 agentic PRs with failed workflows | [D-abs] |
| A10 | Hindi et al., IEEE Access 2026 | 12,433 agentic PRs, 1,495 repositories | "84.2% closed without inline reviewer feedback"; rejection odds decline over time | [D-abs] |
| A11 | Asdaque et al., MSR 2026 | 22,953 PRs of 1,719 "vibe coders" | Lower-experience vibe coders' PRs get 4.52 times more review comments, 31 % lower acceptance, stay open 5.16 times longer | [D-abs] |
| A12 | Bhavnagri, IJRASET 2026 | 2,743,854 AIDev PRs | Merge rate falls from 91.58 % (no stars) to 60.05 % (1,000 stars or more); "75.8 percent of agent pull requests carry no recorded human review" in the enriched subset | [D-abs]; journal of low standing (inf) |
| A13 | Khosravani et al., arXiv 2026 | World of Code, 180 million repositories | Multi-method detection finds 850,157 Claude Code commits in one snapshot, bot-account lookup only 28,154 (3.3 %); "a PR census misses 79% of commit-detected Claude Code adopters" | [D-abs] |
| A14 | Kashif et al., TOSEM 2025 | 613 snippets, survey of 111 practitioners | 76.6 % always or sometimes self-declare AI-generated code; 23.4 % never | [D-abs] |
| A15 | Liu et al., "Debt Behind the AI Boom", arXiv 2026 | 302.6k AI-authored commits, 6,299 repositories, static analysis before and after | 7.5 % to 14.8 % of each assistant's commits introduce at least one issue; "22.7% of tracked AI-introduced issues still survive at the latest version" | [D-abs] |
| A16 | Siddiq et al., IST 2026 | 1,293 security-related agentic PRs from AIDev | Security-related agentic PRs "exhibit lower merge rates and longer review latency" | [D-abs] |

Reading of the AI-era evidence (inf):

- Agents raise the number of Change Requests per person (A6) while acceptance stays below the human rate (A7, A8) and much of the review is missing or silent (A10, A12). The decision "can I merge this Change Request?" therefore moves from a judgement on one change to a triage over many changes.
- A5 names the evidence that a reviewer of agent work needs: test results, verification, static analysis, rationale and an audit trail. A5 also names the weakness: the agent compiles its own evidence. An index that records Pipeline Runs, test results and quality gate results from the Providers is independent of the agent that wrote the change.
- Developers misjudge the effect of AI tools on their own speed (A3), and DORA reports instability with AI adoption (A1, A2). The questions Q74 "What is the impact of tools on productivity?" and Q59 "What are effective metrics for ship quality?" of BZ14 cannot be answered from perception.
- "Who wrote this?" becomes a two-part question: which Account, and whether an agent produced the change. A13 shows that one signal underestimates agent work by a factor of about 30.

## 5. CI needs: build failures, flaky tests and test run time

| # | Source | Finding | Evidence |
|---|---|---|---|
| T1 | Luo et al., FSE 2014 | 201 commits that likely fix flaky tests in 51 open-source projects; the top three categories are "Async Wait, Concurrency, and Test Order Dependency" (finding F.1). The paper cites Google: "1.6M test failures on average each day in the past 15 months, and 73K out of 1.6M (4.56%) test failures were caused by flaky tests" (section 1) | [D]; the Google number is [C] in Luo |
| T2 | Memon et al., ICSE-SEIP 2017 | Google's TAP: "more than 13K code projects, requiring 800K builds and 150 Million test runs" per day; testing each change made "compute resources ... growing quadratically" from code submission rate and test pool size, each "growing roughly linearly"; of 5.5 million affected test targets, 1.23 % "actually found a test breakage"; goal: "distilling test results data to inform developers, while they write code" (abstract, section I, Table II) | [D] |
| T3 | Lam et al., ISSTA 2019 (Microsoft) | "although the number of distinct flaky tests may be low, the percentage of failing builds due to flaky tests can be substantial" | [D-abs] |
| T4 | Gruber and Fraser, ICST 2022 | 335 professional developers and testers; 51 % meet flaky tests at least weekly; developers fear "the loss of trust in the test outcomes" more than compute cost and want "IDE plugins to detect flaky code" and "dashboards showing test outcomes over time" (abstract, PDF pp. 1 and 10) | [D] |

Reading (inf): the questions of the Technical lead, "which commits are coming, which Change Requests and Issues belong to them, which builds, are there flaky tests, why does the test run time grow", map to FM10 questions 14, 32 to 35 and to T1 to T4. Answering "is this test flaky?" needs the outcome of the same test in several attempts of a Pipeline Run for the same Commit; answering "why does the run time grow?" needs the duration of each test over the Pipeline Runs of a Project, joined with the Commits that added tests. Goal G17 proposes the stored test results; the derived values (flakiness, duration trend) are not named in the vision (section 11, gap 5). No primary source found measures test-suite run time growth in projects of the size of BUSY's projects; T2 is Google-scale. UNVERIFIED for projects with fewer than 100 developers.

## 6. Needs that arise from multi-tool setups

The hypothesis of JG: a Project uses two GitLab instances plus the customer's Jira; the internal tracker serves the team and holds confidential detail, the customer tracker shows what the customer may see; Issues are synced between Jira and GitLab; the user needs Links across the tools and fewer clicks.

| # | Source | Finding | Evidence |
|---|---|---|---|
| M1 | Bertram et al., "Communication, Collaboration, and Bugs: The Social Nature of Issue Tracking in Small, Collocated Teams" (CSCW 2010) | The issue tracker is "a focal point for communication and coordination for many stakeholders within and beyond the software team. Customers, project managers, quality assurance personnel, and programmers all contribute" | [D-abs], read from the 2009 version titled "... in Software Engineering"; the CSCW 2010 bibliographic data is UNVERIFIED |
| M2 | Wohlrab et al., Requirements Engineering 2018 | 24 interviews in 15 industrial projects; challenge (1) "collaboration across team and tool boundaries" | [D-abs] |
| M3 | Speth et al., 2021 and 2023 (Gropius) | Issues of independently developed components "are typically managed in separate, isolated issue management systems"; identifying dependencies across Jira, GitHub and Redmine "is time-consuming and requires manual searching" | [D-abs] |
| M4 | Montgomery et al., MSR 2022 | Dataset of 16 public Jira instances, 1,822 projects, 2.7 million issues, 1 million issue links; motivates "cross-tool analysis" | [D-abs] |
| M5 | Montgomery et al., TOSEM 2026 | 26 practitioners; 14 problems including "issue findability", "zombie issues", "workflow bloat"; problems depend on "ITS configuration, workflow stage and team size" | [D-abs] |
| M6 | K C Pragyan et al., RE 2026 (Moodle) | "only 818 of 23,169 (≈3.5%) feature request issues in Moodle's Jira link back to a community forum"; the transition is "largely ad hoc" | [D-abs] |

What I did not find: a primary study of one project that keeps a confidential internal tracker next to a customer-facing tracker, or of the synchronisation of Issues between Jira and GitLab, or of the information needs that confidentiality creates. No primary evidence found (Consensus and Semantic Scholar searches of 2026-11-19, queries in the reference list). The hypothesis of the technical lead stays a hypothesis.

Consequences for Binocular (inf):

- A Project with two GitLab Sources and one Jira Source has two or three ITS Sources. `CONTEXT.md` defines a Project as a set of Sources, so the data model admits several ITS Sources; constraint C11 restricts only the Legacy mount to one Source per Source kind. Goal G1 names git, GitHub and GitLab as Providers, not Jira.
- A synced Issue exists twice, once per ITS Source. `CONTEXT.md` defines a Link as "reported by the provider or derived from a Mention"; a sync tool writes a reference into one or both Issues, so the Link between the two copies is either a Reported Link or a Mention. No glossary term names the relation "same work item in two trackers".
- ADR 0004 defers "authorization depth beyond authenticated read (every Reader may read every Project)". A customer Reader therefore sees the internal tracker of the same Project. A Project per audience (one Project with the customer Jira, one with the internal tracker) works inside non-goal N7 but loses the Links across the two Projects.

## 7. "If it is not integrated, it is not used"

| # | Source | Finding | Evidence |
|---|---|---|---|
| I1 | Johnson et al., ICSE 2013 | 20 developers interviewed; "all of our participants felt that use is beneficial"; "false positives and the way in which the warnings are presented, among other things, are barriers to use" | [D-abs]; full text not opened (the author PDF URL returned no file) |
| I2 | Sadowski et al., "Tricorder", ICSE 2015 | At Google the FindBugs "command-line tool was used by only 35 developers in 2014 (and by 20 of those only once)"; showing FindBugs results in code review earlier "ran into scaling problems (resulting in stale or delayed results)"; "TRICORDER has seen success as a part of the standard developer workflow" (section II); analyses with a "not useful" rate of 10 % or more are put on probation (section IV) | [D] |
| I3 | Sadowski et al., CACM 2018 | The FindBugs dashboard saw little use because it was outside the developers' workflow; analysis must be integrated into the workflow and on by default | [C]: known only from a search-result summary; the ACM pages returned HTTP 403 |
| I4 | Gruber and Fraser 2022 (T4) | Developers ask for "IDE plugins" for flaky tests | [D] |
| I5 | WE22, H1 | Integration "in the existing infrastructure (e.g. GitLab CI/CD)" | [D] p. 43 |
| I6 | MO26, section 7.1 | Setup complexity of the old Binocular was a reason not to build on Binocular | [D] pp. 53–54 |
| I7 | Bomström et al. 2023 (L7) | A passive dashboard that disturbs "only when attention is needed" was preferred | [D-abs] |

Reading (inf): I2 is the strongest primary evidence: a tool outside the workflow had 35 users in a company of tens of thousands of engineers, the same analyses inside code review were used. For Binocular, the places in the workflow are the Change Request page of the Provider, the IDE (goal G14) and the agent host (goal G10). The technical lead's concern that an IntelliJ plugin and a VS Code plugin cost "enormous overhead for the resources available" is a cost statement no source measures; an MCP mount reaches every agent host that speaks MCP with one implementation, which is cheaper than one plugin per IDE (inf). Undecided: whether the `mcp` mount or the IntelliJ plugin is the first in-workflow consumer for the Technical lead; the trigger is decision B19 of [`story-map.md`](../project/story-map.md).

## 8. Does pre-aggregation reduce LLM tokens and errors against live provider MCP servers?

| # | Source | Finding | Evidence |
|---|---|---|---|
| P1 | Luo et al., "MCP-Universe", arXiv 2508.14704 | 11 real MCP servers in 6 domains; in Repository Management (GitHub MCP server) the best model, GPT-5, solves 30.30 %, Claude-4.0-Sonnet 12.12 % (Table 3); "the number of tokens increases rapidly as the number of interaction steps grows" (section 4.3) | [D] HTML read to character 100,000 |
| P2 | Gross and Revelle, ACM Hypertext 2026 | A cost model of the ReAct loop: token consumption "is quadratic in the number of tool-use cycles"; which factor dominates is "an open empirical problem" | [D-abs] |
| P3 | Anthropic, "Code execution with MCP", 2025-11-04 | Code execution "reduces the token usage from 150,000 tokens to 2,000 tokens", for one example task (Google Drive transcript to Salesforce); no method published | [V], illustrative |
| P4 | Parmar, "Separating Intelligence from Execution: A Workflow Engine for the Model Context Protocol", arXiv 2605.00827 | One Kubernetes task over 2 MCP servers; "reduces per-execution token cost by over 99%" | [D-abs]; single case, preprint |
| P5 | Fan et al., "MCPToolBench++", arXiv 2508.07575 | "the textual descriptions of tool and the parameters have long token length" and limit the number of tools per run | [D-abs] |
| P6 | Heander et al., arXiv 2610.21914 | For 465 agentic PRs, each CodeHealth point is associated with 3.5 % to 6.1 % lower token cost of agentic review | [D-abs] |

Conclusion: no primary evidence found that compares, for software-engineering questions, an agent that reads a pre-aggregated store (such as Binocular's `mcp` mount) with an agent that calls GitHub, GitLab or Jira MCP servers live, measured in tokens, tool calls or correctness. P1 and P2 make the expectation plausible: every extra tool call grows the context, and a question that joins a Commit, its Change Request, its Issue in another tracker and its Pipeline Runs needs at least four live calls on two servers (inf). P3 and P4 measure a different design (code execution, workflow replay), not a stored index.

Undecided: whether Binocular's `mcp` mount answers the questions of section 9 with fewer tokens, fewer tool calls and fewer wrong answers than an agent with the provider MCP servers. Proposal: the five questions of backlog item B18 run in both set-ups on one Project, and the product team records tokens, tool calls, wall time and correctness against the Source. The trigger that settles the question is that measurement, before the planning of v2.0.

## 9. Synthesis: informed decisions per role

Columns: the need as a question with its source; the roles that decide on the need (SE = Software engineer, TL = Technical lead, PM = Project manager, TU = Tutor); the verdict with AI agents; whether collecting the answer stays laborious with an AI assistant, and from which Source kinds; the decision; the Facts and planned data that answer the need. "Laborious" means that the answer needs data from at least two Source kinds or from the history of a Source, which a live provider read does not give (inf).

| # | Need (source) | Roles | Verdict with AI and agents | Still laborious with AI? Data and Source kinds | Informed decision | Binocular data that answers the decision |
|---|---|---|---|---|---|---|
| D1 | "How effective are the quality gates we run at checkin?" (BZ14 Q50, Essential 62.4 %, rank 3) | TL, PM | More pressing: agentic PRs fail CI (A8, A9) and AI-introduced issues survive (A15); DORA ties AI to lower stability (A1, A2) | Yes: gate results per Commit over months, joined with later Issues; CI, QA, ITS, VCS | May agent-authored Change Requests merge with less human review when the gate is green? | Pipeline Runs, test results (G17), quality gate results (G16), Issues linked to Commits, agent attribution (gap 1) |
| D2 | "What tools can help us measure and estimate the risk associated with code changes?" (BZ14 Q42, Essential 47.8 %, testers 70.6 %) | TL, SE | More pressing: acceptance of agentic Change Requests is lower (A7) and review is often silent (A10) | Yes: size, touched files, Ownership of touched lines, prior failures; VCS, CI, ITS | Can I merge this Change Request, and who must review it? | Change Request, its Commits and diff hunks, Ownership, Pipeline Runs, review state (gap 2), agent attribution (gap 1) |
| D3 | "What is the impact of a code change or requirements change to the project and tests?" (BZ14 Q40, Essential 52.1 %) | SE, TL | More pressing for tests, unchanged for code structure: code-graph tools answer call impact (alternatives.md rows 12 to 14) | Yes for tests: which tests ran and failed after Commits that touched the same files; VCS, CI | Which tests and which reviewers does this change need? | Commits, diff hunks, test results per Pipeline Run (G17) |
| D4 | "What caused this build to break?" and "Which changes caused the tests to fail and thus the build to break?" (FM10 questions 32 and 35) | TL, SE | More pressing: more Change Requests per day per person (A6) and agent-dependent CI reliability (A9) | Yes when the failure is flaky or spans several Commits; CI, VCS | Is the red Pipeline Run caused by this Change Request, by a flaky test, or by an earlier Commit? | Pipeline Runs with attempts, test results (G17), Commits between two Pipeline Runs |
| D5 | "Are there flaky tests?" (technical lead hypothesis; T1, T3, T4) | TL | More pressing (inf): flakiness grows with the number of runs, and developers fear the loss of trust in test outcomes (T4) | Yes: outcomes of one test over attempts on one Commit; CI | Do I re-run, quarantine or fix this test? | Test results per attempt of a Pipeline Run (G17); flakiness as a derived value (gap 5) |
| D6 | "Why does the test run time grow?" (technical lead hypothesis; T2) | TL, PM | Unchanged (inf); T2 shows the mechanism at Google scale only | Yes: test duration over Pipeline Runs joined with Commits that added tests; CI, VCS | Which tests or which change made the suite slower, and is splitting the suite worth the cost? | Test results with duration (G17), Commits; duration trend as a derived value (gap 5) |
| D7 | "Why was the code implemented this way?" (KDV07, 44 % unsatisfied) and "Why were they [these changes] introduced?" (FM10 question 9); Rationale (PA18 N3) | SE, TL | More pressing: rationale of agent-written code is in no person's memory; A5 names "Clear Rationale and Communication" as a merge criterion | Yes: Commit to Change Request to Issue to Notes, across Providers; VCS, ITS | Do I keep, change or revert this code? | Commit, Links, Mentions, Change Request, Issue, Notes; the line-level answer of goal G14 |
| D8 | "Who owns this piece of code? / Who modified it the latest?" (FM10 question 18) | SE, TL, TU | Changed meaning: an agent can write under a person's Account (A13) | Yes: Ownership plus agent attribution; VCS, ITS | Whom do I ask about this code, and who answers for it? | Ownership, Accounts, agent attribution (gap 1) |
| D9 | "Who is working on what?" (FM10 question 1) and "What have my coworkers been doing?" (KDV07, most frequent need) | TL, PM, TU | More pressing: agents are additional actors (A5, A6) | Yes in multi-tool setups: assignees in two or three trackers plus Commits; ITS, VCS | Who does what now, and where do two people or agents work on the same thing? | Issues of every ITS Source, Change Requests, Commits, Accounts; Links between Issues of two ITS Sources (gap 3) |
| D10 | "What kinds of mistakes do developers make in their software? Which ones are the most common?" and "In what places in their software code do developers make the most mistakes?" (BZ14 Q2, Q3; Worthwhile+ 98.3 % and 94.0 %) | TL | More pressing: rejection reasons of agentic Change Requests are now catalogued (A7, A8) | Yes: bug-fixing Issues linked to the Commits that introduced the lines; VCS, ITS, QA | Where do I add review rules or guidance for agents? | Issues, Links, Ownership, quality issues (G16), agent attribution (gap 1) |
| D11 | "How does the age of code affect its quality, complexity, maintainability, and security?" (BZ14 Q69) and "is agent-written code maintainable?" | TL, PM | More pressing: A15 measures AI-introduced issues that survive | Yes: quality measures per file over time joined with authorship; QA, VCS | Do I schedule refactoring of agent-written code? | Quality analyses (G16), Ownership with Commit dates, agent attribution (gap 1) |
| D12 | "What are effective metrics for ship quality?" (BZ14 Q59) and Q60 on release decisions | PM | More pressing (inf): DORA reports lower stability with AI adoption (A1, A2) | Yes: trends of failing Pipeline Runs, quality gates, bug Issues per release; CI, QA, ITS | Is this release good enough to ship? | Pipeline Runs, quality gate results (G16), Issues, Refs (tags) |
| D13 | "What is the impact of tools on productivity?" (BZ14 Q74, Essential 50.5 %) | PM | More pressing and contested: perceived +20 % against measured −19 % (A3) | Yes: objective cycle times and their split by agent attribution; VCS, ITS, CI | Does the team's use of agents pay off? | Change Request open and merge times, Commits, Pipeline Runs, agent attribution (gap 1); team level only (D14) |
| D14 | Individual measurement: Q70 to Q72, Q75 (BZ14 Table 3, Unwise up to 25.5 %) against the Tutor's grading duty | TU, PM | More pressing for Tutors: students use agents, and lines of code alone mislead (WE22 p. 40; Tushev et al. 2019) | Yes: contributions across Commits, Issues, Notes, Change Requests and Pipeline Runs, with AI disclosure; VCS, ITS, CI | Is the work distribution of the team fair, and which student needs feedback? | Commits, Issues with assignees, Notes, Change Requests, Ownership over time, agent attribution (gap 1); Pseudonymization (goal G11) |
| D15 | Review workload: "Who to assign a code review to?" (FM10 question 5); reviewer needs N1 to N7 (PA18) | TL | More pressing: lower-experience vibe coders produce 4.52 times more review comments (A11) | Yes: reviewers, review comments and outcomes per Change Request; ITS | Who reviews next, and which Change Requests do I reject early? | Change Requests, Notes, review state (gap 2), Ownership |
| D16 | "Which branches conflict with the reference branch, and how large is the pending merge?" (MO26) | SE, TL | More pressing (inf): agents open many parallel branches (A6) | Yes: merge-base and conflict computation over all active branches; VCS | Which branch do I merge or rebase first? | Commits and Refs of every active branch (Ref selection); branch divergence as a derived value (gap 6) |
| D17 | Ticket overview across Jira and GitLab, internal and customer view (technical lead hypothesis; M1 to M5) | PM, TL | Unchanged; no AI-era evidence found | Yes: two or three ITS Sources and the Links between copies of one Issue; ITS | What does the customer see, and is the internal work behind each customer Issue done? | Issues of several ITS Sources, Links between Issues (gap 3), visibility per Source (gap 4) |
| D18 | "Has progress been made on blockers (blocking work items) in your milestone?" (FM10 question 30); release planning (BZ12 section V) | PM | Unchanged | Partly: Issue links and states over time; ITS | Do I move scope out of the milestone? | Issues, Links between Issues, Current state over time |
| D19 | Code-navigation questions such as "Where is this method called or type referenced?" (SMD06 question 12); "How do I avoid reinventing the wheel by sharing and/or searching for code?" (BZ14 Q84) | SE | Less pressing for Binocular: coding agents and code-graph tools answer at one revision (alternatives.md rows 12 to 14) | No, inside the IDE | None that Binocular informs | None |
| D20 | Customer usage: "How do users typically use my application?" (BZ14 Q27, rank 1) and Q18 | PM | Unchanged; outside Binocular | Not answerable from VCS, ITS, CI or QA | None that Binocular informs | None; no Source kind holds telemetry (non-goal of this file, inf) |

## 10. Killer objections

| # | Objection | Evidence-based counter | Honest concession |
|---|---|---|---|
| K1 | "An agent with the GitHub or GitLab MCP server, or with `gh` or `glab`, already answers this." | The provider MCP servers read the current state of one Provider instance live ([`alternatives.md`](./alternatives.md), rows 9 and 10). Decisions D1, D5, D6, D11 and D13 need history over many Pipeline Runs or analyses; D7, D9 and D17 need Links across Providers (GitLab and Jira); an item that a Source no longer holds is gone from a live read but stays in the Facts (constraint C17). Every live call grows the context (P1, P2), and the best model solved 30.30 % of GitHub tasks in MCP-Universe (P1). A5 warns that review evidence assembled by the agent itself is not independent; the Facts come from the Providers with their lineage (goals G4, G5). | For one question about the current state of one Change Request at one Provider instance, the provider MCP server is sufficient and fresher than Binocular v1.0, whose data is as fresh as the latest completed Indexing Run ([`vision.md`](../project/vision.md), section "Known limits"). No measurement shows that Binocular saves tokens or errors (section 8). |
| K2 | "Just prompt the LLM; the LLM summarises the repository." | LLM summaries need the data first: the tutor tools that summarise student contributions with an LLM extract the data with PyDriller first (de Miranda et al. 2024) [D-abs]. Developers' perception of AI benefit is wrong by 39 percentage points (A3), so an LLM answer that names no Facts cannot settle D13. Goal G12 gives every consumer the same value for the same metric. | LLM summaries help Tutors: AutoVCS summaries made TA grading more consistent, not faster (Presler-Marshall et al. 2023) [D-abs]. Binocular should feed such summaries, not compete with them (inf). |
| K3 | "Nobody opens another dashboard." | The backend has no user interface (non-goal N2); its consumers are the IDE plugin (goal G14) and agent hosts (goal G10), which are inside the workflow (I2). | The `binocular-frontend-new` views are outside the developer workflow, and I2 shows what happens to tools outside the workflow. MO26 rejected the old Binocular for setup complexity (I6). |
| K4 | "Measuring individuals is unwise." | The Tutor must grade individuals; primary studies find GitHub contributions correlated with peer ratings (Hundhausen et al. 2023, 23 teams, 117 students) [D-abs]. Pseudonymization (goal G11) protects data subjects in demos and LLM requests. | BZ14 Table 3: up to 25.5 % rate individual productivity questions Unwise. Tushev et al. 2019 call GitHub metrics as a proxy for team performance "risky" [D-abs]; Kopec-Harding et al. 2023 found no consistent association between inequality of contribution and grades or SonarQube quality [D-abs]. |
| K5 | "AI makes these questions obsolete." | DORA 2025 calls AI an amplifier and lists "Healthy data ecosystems" and "AI-accessible internal data" among the seven capabilities that magnify AI's benefit (A2) [V]. Agentic Change Requests add needs D1, D2, D8 and D15. | Code-navigation needs (D19) shrink for Binocular. |
| K6 | "DevLake, GitLab Orbit or CodeScene already do this." | [`alternatives.md`](./alternatives.md), section 4, item 7, owns the comparison. | GitLab Orbit links merge requests, pipelines and work items for GitLab Sources ([`alternatives.md`](./alternatives.md), row 11). |

## 11. Gaps in Binocular's vision implied by the findings

The Product Owner's Proposals of 2026-11 already cover the Technical lead and the Project manager as stakeholders, Sonar as Source kind QA (goal G16), test results of Pipeline Runs (goal G17) and the freshness of the data for operative roles (deferred decision in [`roadmap.md`](../project/roadmap.md)). The gaps below are not covered by those Proposals.

1. **Agent attribution of Commits and Change Requests.** `CONTEXT.md` has no term for "an agent produced this change". Evidence: A13 (one signal finds 3.3 %), A14, decisions D1, D2, D8, D10, D11, D13, D14. Proposal: the Facts record the raw signals as the Provider reports them (commit trailers such as `Co-Authored-By`, the author type of a Change Request, bot Accounts), and `core` derives the attribution as a projection, so a better detector can rebuild the attribution without an Indexing Run. Undecided: the signals and the term; the trigger is the data model on paper (constraint C1).
2. **Review state of Change Requests.** `CONTEXT.md` defines a Note as discussion text; approvals, requested reviewers and review verdicts are not named. Evidence: D2, D15, A10, A12. Undecided: whether a review verdict is a Note, an attribute of the Change Request or an entity of its own; the trigger is the data model on paper (constraint C1).
3. **Jira as a Provider and Links between Issues of two ITS Sources.** Goal G1 names git, GitHub and GitLab only; no term names the relation between the two copies of a synced Issue. Evidence: D9, D17, M2, M3; no primary study of ticket sync found (section 6). Undecided: whether Jira joins a release; the trigger is the decision on the priority of the Project manager (backlog item B19).
4. **Visibility per Source.** ADR 0004 lets every Reader read every Project; an internal tracker and a customer tracker in one Project are visible to the same Readers. Evidence: D17; no primary study found. Undecided: authorization below the Project, already a deferred decision of ADR 0004; the multi-tool setup of JG is the first concrete case.
5. **Derived CI values: flakiness per test and test duration trend.** Goal G17 stores test results; goal G12 places metrics in v3.0. Evidence: D5, D6, T1 to T4. Proposal: flakiness per test (outcomes over the attempts of a Pipeline Run for one Commit) and the duration trend per test become the first metric candidates of goal G12. Undecided: the release; the trigger is the settlement of goal G12.
6. **Branch divergence and merge-conflict awareness.** Evidence: D16, MO26 (overview of conflicting files rated median 5 of 5). The vision names no value derived from several active Refs. Undecided: whether the backend computes conflicts (a JGit merge per pair of Refs) or a consumer computes them; the trigger is a cost measurement under non-goal N14.
7. **A benchmark of the agent surface against live provider MCP servers.** The vision's Undecided answer to the objection "an agent with the MCP server of GitHub or GitLab answers these questions already" ([`vision.md`](../project/vision.md), section "Alternatives considered") has no measurement behind it (section 8). Proposal: the five questions of backlog item B18 are chosen from decisions D1, D2, D4, D7 and D9 and run in both set-ups.
8. **Tutor data beyond line counts.** WE22 (p. 40) names Issues and CI builds without user information and lines of code as a misleading measure; students now use agents. Evidence: D14. Proposal: the Tutor views read the Account that triggered a Pipeline Run, the assignees of Issues and agent attribution (gap 1). Undecided: which of these values the frozen schema of the Legacy mount can carry (constraint C3); the trigger is the parity work of step R1.

## 12. Recommendation

Proposal: every recommendation in this section is a proposal until the Product Owner accepts it.

1. Frame Binocular's value as the decisions D1, D2, D4, D5, D7, D9 and D14 of section 9: each needs history or Links across Source kinds, and each is more pressing with agents. Decisions D19 and D20 are out of scope.
2. Settle gaps 1 and 2 (agent attribution, review state) on paper before the first line of code (constraint C1), because both change the Facts of Commits and Change Requests, and constraint C13 forbids Fact migrations after v1.0.
3. Do not claim token savings against live MCP servers until the benchmark of gap 7 has run.
4. Treat the multi-tool setup (gaps 3 and 4) as a hypothesis of one project until a second project or a survey inside BUSY confirms it; no primary literature describes the internal-versus-customer tracker setup.

## 13. Open questions (UNVERIFIED)

- The full list of 145 questions with ratings: the appendix MSR-TR-2013-84 names the files `145Questions.xlsx` and `Categories.xlsx`, which I did not obtain.
- Which professional group the second block of HU20 Table 7 shows (Q46 on Fortify and Sonar, 69.2 % Essential).
- The full text of Johnson et al. 2013 and of Sadowski et al. CACM 2018 (claim I3).
- Full texts of the AI-era papers A6 to A16, P2, P4 to P6 and M1 to M6; only abstracts were read.
- The DORA full reports (respondent counts of the 2024 survey, the method behind the numbers of A1).
- Evidence on test-suite run time growth in projects of fewer than 100 developers.
- Any primary study of confidential internal trackers next to customer trackers, or of Jira-GitLab Issue sync.
- Whether Begel and Zimmermann's program managers correspond to the proposed Project manager or partly to the Technical lead; BZ14 has no technical-lead role.

## References

Accessed 2026-11-17 to 2026-11-19.

- Begel, A., Zimmermann, T. Analyze This! 145 Questions for Data Scientists in Software Engineering. ICSE 2014. DOI 10.1145/2568225.2568233. PDF: https://thomas-zimmermann.com/publications/files/begel-icse-2014.pdf
- Begel, A., Zimmermann, T. Appendix to Analyze This! Technical Report MSR-TR-2013-84, 2013. https://andrewbegel.com/papers/MSR-TR-2013-84.pdf
- Buse, R.P.L., Zimmermann, T. Information Needs for Software Development Analytics. ICSE 2012. DOI 10.1109/ICSE.2012.6227122. PDF: https://thomas-zimmermann.com/publications/files/buse-icse-2012.pdf
- Ko, A.J., DeLine, R., Venolia, G. Information Needs in Collocated Software Development Teams. ICSE 2007. DOI 10.1109/ICSE.2007.45. PDF: https://faculty.washington.edu/ajko/papers/Ko2007InformationNeeds.pdf
- Sillito, J., Murphy, G.C., De Volder, K. Questions Programmers Ask During Software Evolution Tasks. FSE 2006. DOI 10.1145/1181775.1181779. PDF: https://www.cs.ubc.ca/~murphy/papers/other/asking-answering-fse06.pdf
- Fritz, T., Murphy, G.C. Using Information Fragments to Answer the Questions Developers Ask. ICSE 2010. DOI 10.1145/1806799.1806828. PDF: https://www.cs.ubc.ca/~fritz/papers/icse10_infofrag_web.pdf
- Huijgens, H., Rastogi, A., Mulders, E., Gousios, G., van Deursen, A. Questions for Data Scientists in Software Engineering: A Replication. ESEC/FSE 2020. DOI 10.1145/3368089.3409717. arXiv 2010.03165
- Pascarella, L., Spadini, D., Palomba, F., Bruntink, M., Bacchelli, A. Information Needs in Contemporary Code Review. PACMHCI 2 (CSCW), Article 135, 2018. DOI 10.1145/3274404. PDF: https://sback.it/publications/cscw2018.pdf
- Rique, T.P. et al. On Adopting Software Analytics for Managerial Decision-Making: A Practitioner's Perspective. IEEE Access 2023 (abstract via Consensus).
- Bomström, H. et al. Information needs and presentation in agile software development. Information and Software Technology 2023 (abstract via Consensus).
- Mörbauer, T. An active conflict awareness visualization for collaborative software development. Diploma thesis, TU Wien, 2026. DOI 10.34726/hss.2026.140094. http://hdl.handle.net/20.500.12708/227999
- Weiß, M. A lightweight and integrated software repository mining and visualisation approach for software engineering education. Diploma thesis, TU Wien, 2022. DOI 10.34726/hss.2022.102022. http://hdl.handle.net/20.500.12708/20308
- Grabner, J. et al. Combining and Visualizing Time-Oriented Data from the Software Engineering Toolset. VISSOFT 2018. DOI 10.1109/VISSOFT.2018.00016 (cited in MO26; not read).
- DORA. Impact of Generative AI in Software Development, 2025. https://dora.dev/ai/gen-ai-report/report/ (vendor)
- DORA. State of AI-assisted Software Development, 2025. https://dora.dev/research/2025/dora-report/; https://cloud.google.com/blog/products/ai-machine-learning/announcing-the-2025-dora-report; https://cloud.google.com/blog/products/ai-machine-learning/from-adoption-to-impact-putting-the-dora-ai-capabilities-model-to-work (vendor)
- DORA. 2024 Accelerate State of DevOps report page. https://dora.dev/research/2024/dora-report/ (vendor; page gives no numbers)
- Becker, J., Rush, N., Barnes, E., Rein, D. Measuring the Impact of Early-2025 AI on Experienced Open-Source Developer Productivity. arXiv 2507.09089, 2025.
- Hassan, A.E., Oliva, G.A., Lin, D., Chen, B., Jiang, Z.M. Towards AI-Native Software Engineering (SE 3.0): A Vision and a Challenge Roadmap. arXiv 2410.06107.
- Hassan, A.E., Li, H., Lin, D., Adams, B., Chen, T.-H., Kashiwa, Y., Qiu, D. Agentic Software Engineering: Foundational Pillars and a Research Roadmap. arXiv 2509.06216. https://arxiv.org/html/2509.06216
- Li, H., Zhang, H., Hassan, A.E. The Rise of AI Teammates in Software Engineering (SE) 3.0. arXiv 2507.15003, 2025; AIDev: Studying AI Coding Agents on GitHub, MSR 2026.
- Domingues, R., Castor, F., Madeiral, F. Bug-Fixing in the Age of AI: Human vs. Agentic Pull Requests. MSR 2026. DOI 10.1145/3793302.3793570.
- Abujadallah, M., Arabat, A., Sayagh, M. Understanding the Rejection of Fixes Generated by Agentic Pull Requests. MSR 2026. DOI 10.1145/3793302.3793592.
- Shah, S.M.A. et al. Reliability of AI Bots Footprints in GitHub Actions CI/CD Workflows. MSR 2026. DOI 10.1145/3793302.3793569.
- Hindi, M. et al. Coding Agents in the Wild: Failure Modes and Rejection Patterns of AI-Generated Pull Requests. IEEE Access 2026. DOI 10.1109/ACCESS.2026.3696573.
- Asdaque, S.A. et al. Novice Developers Produce Larger Review Overhead for Project Maintainers while Vibe Coding. MSR 2026. DOI 10.1145/3793302.3793597.
- Bhavnagri, P. AI Coding Agents on GitHub: Repository Popularity as a Hidden Confounder. IJRASET 2026. DOI 10.22214/ijraset.2026.84804.
- Siddiq, M.L. et al. Security in the Age of AI Teammates. Information and Software Technology 2026. arXiv 2601.00477.
- Khosravani, A. et al. Detecting AI Coding Agents in Open Source: A Validated Multi-Method Census of 180 Million Repositories. arXiv 2026 (abstract via Consensus).
- Kashif, S.M. et al. On Developers' Self-Declaration of AI-Generated Code: An Analysis of Practices. TOSEM 2025 (abstract via Consensus).
- Liu, Y. et al. Debt Behind the AI Boom: A Large-Scale Empirical Study of AI-Generated Code in the Wild. arXiv 2026 (abstract via Consensus).
- Luo, Q., Hariri, F., Eloussi, L., Marinov, D. An Empirical Analysis of Flaky Tests. FSE 2014. DOI 10.1145/2635868.2635920. PDF: https://mir.cs.illinois.edu/marinov/publications/LuoETAL14FlakyTestsAnalysis.pdf
- Memon, A. et al. Taming Google-Scale Continuous Testing. ICSE-SEIP 2017. DOI 10.1109/ICSE-SEIP.2017.16. PDF: https://research.google.com/pubs/archive/45861.pdf
- Lam, W., Godefroid, P., Nath, S., Santhiar, A., Thummalapenta, S. Root Causing Flaky Tests in a Large-Scale Industrial Setting. ISSTA 2019. DOI 10.1145/3293882.3330570.
- Gruber, M., Fraser, G. A Survey on How Test Flakiness Affects Developers and What Support They Need To Address It. ICST 2022. arXiv 2203.00483.
- Bertram, D. et al. Communication, Collaboration, and Bugs: The Social Nature of Issue Tracking in Small, Collocated Teams. CSCW 2010 (abstract via Consensus).
- Wohlrab, R. et al. Collaborative traceability management: a multiple case study. Requirements Engineering 2018 (abstract via Consensus).
- Speth, S. et al. Cross-Component Issue Metamodel and Modelling Language, 2021; Integrating Issue Management Systems of Independently Developed Software Components, 2023 (abstracts via Consensus).
- Montgomery, L. et al. An alternative issue tracking dataset of public Jira repositories. MSR 2022; Smells Depend on the Context, TOSEM 2026 (abstracts via Consensus).
- K C, Pragyan et al. From Community Forums to Issue Trackers: A Moodle Case Study. RE 2026 (abstract via Consensus).
- Johnson, B., Song, Y., Murphy-Hill, E., Bowdidge, R. Why Don't Software Developers Use Static Analysis Tools to Find Bugs? ICSE 2013. DOI 10.1109/ICSE.2013.6606613. https://research.google/pubs/why-dont-software-developers-use-static-analysis-tools-to-find-bugs/
- Sadowski, C., van Gogh, J., Jaspan, C., Söderberg, E., Winter, C. Tricorder: Building a Program Analysis Ecosystem. ICSE 2015. DOI 10.1109/ICSE.2015.76. PDF: https://static.googleusercontent.com/media/research.google.com/en//pubs/archive/43322.pdf
- Sadowski, C. et al. Lessons from Building Static Analysis Tools at Google. CACM 61(4), 2018. DOI 10.1145/3188720 (not opened; HTTP 403).
- Luo, Z. et al. MCP-Universe: Benchmarking Large Language Models with Real-World Model Context Protocol Servers. arXiv 2508.14704. https://arxiv.org/html/2508.14704
- Gross, C., Revelle, M. A Cost Model for Token Consumption of Hypermedia and the Model-Context-Protocol in Agentic Loops. ACM Hypertext 2026. DOI 10.1145/3800935.3830851.
- Anthropic. Code execution with MCP: Building more efficient agents. 2025-11-04. https://www.anthropic.com/engineering/code-execution-with-mcp (vendor)
- Parmar, A.S. Separating Intelligence from Execution: A Workflow Engine for the Model Context Protocol. arXiv 2605.00827.
- Fan, S. et al. MCPToolBench++. arXiv 2508.07575.
- Heander, L. et al. CodeHealth Predicts the Token Cost of Agentic Code Review. arXiv 2610.21914.
- Hundhausen, C.D. et al. Combining GitHub, Chat, and Peer Evaluation Data to Assess Individual Contributions to Team Software Development Projects. ACM TOCE 2023 (abstract via Consensus).
- Kopec-Harding, K. et al. The impact of unequal contributions in student software engineering team projects. JSS 2023 (abstract via Consensus).
- Tushev, M. et al. Using GitHub in large software engineering classes. An exploratory case study. Computer Science Education 2019 (abstract via Consensus).
- Presler-Marshall, K. et al. Improving Grading Outcomes in Software Engineering Projects Through Automated Contributions Summaries. ICSE-SEET 2023 (abstract via Consensus).
- de Miranda, F. et al. LLM-based Individual Contribution Summarization in Software Projects. SIGCSE Virtual 2024 (abstract via Consensus).

Search queries of 2026-11-19 for section 6 (Consensus and Semantic Scholar): "multiple issue trackers in one software project customer-facing and internal issue tracker synchronization traceability"; "issue tracking customer collaboration internal tracker confidential multiple tools software organization interview" (Semantic Scholar timed out).
