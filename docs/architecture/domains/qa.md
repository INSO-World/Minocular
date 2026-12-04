# QA

> Domain area `qa` of the [catalog](README.md). Terms: [`CONTEXT.md`](../../../CONTEXT.md), Quality analysis. Ports ([`ports.md`](../ports.md)): `QaSource`, Proposal (goal G16 of [`vision.md`](../../project/vision.md)). The model across the domain areas: [`domain-model.md`](../domain-model.md).

## Purpose

Proposal (goal G16 of [`vision.md`](../../project/vision.md)): the domain area `qa` holds the code-quality analyses of a Project and the Commit that each analysis ran on.

## Quality analysis

Decision (Product Owner, 2026-11-21) on the shape only; goal G16 of [`vision.md`](../../project/vision.md), which adds the Source kind QA, stays a Proposal without a release. A Quality analysis is an entity keyed by its QA Source and the Provider's key of the analysis, with the Link "runs for" to the Commit that the analysis analysed. The quality gate status, such as `OK` or `ERROR`, and each measure, as `measure[coverage]`, are attributes of the Quality analysis, not of the Commit. The branch or the Change Request for which the analysis ran is a Provider attribute of the Quality analysis.

| # | Starting point | Statement that the Indexing Run reads | Result |
|---|---|---|---|
| 1 | The store holds the Commit `abc123` and no Quality analysis of QA Source Q. | Indexing Run R7 reads the analysis `AX-1` of Q, which ran on 2026-11-22T08:00Z on the branch `main` for the revision `abc123`, with the quality gate status `OK` and the measure coverage 81.2. | The store appends the Quality analysis (Q, `AX-1`) with the quality gate status `OK`, `measure[coverage]` 81.2, the branch `main`, and the Link "runs for" to the Commit `abc123`. |
| 2 | The store holds the Quality analysis (Q, `AX-1`) of row 1 for the Commit `abc123`. | Indexing Run R7 reads the analysis `AX-2` of Q, which ran on 2026-11-22T09:00Z for the Change Request `#215` on the revision `abc123`, with the quality gate status `ERROR`, because the new-code period of `AX-2` counts only the lines of `#215`. | The store appends the Quality analysis (Q, `AX-2`) with the quality gate status `ERROR`, the Change Request `#215`, and the Link "runs for" to the Commit `abc123`. The Commit `abc123` has two Quality analyses that disagree, and no Fact of the Commit says `OK` or `ERROR`. |

Rejected: the quality gate status and the measures as Facts of the Commit, because two Quality analyses of one Commit, such as one for a branch and one for a Change Request, may give two quality gate statuses, and the Facts of the Commit would show a change of the quality gate status where none happened.

Undecided: whether the Change Request of a Quality analysis becomes a Link to the Change Request of an ITS Source of the Project; the trigger is the release of goal G16.
