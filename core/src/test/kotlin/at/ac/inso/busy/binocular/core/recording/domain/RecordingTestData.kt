package at.ac.inso.busy.binocular.core.recording.domain

import at.ac.inso.busy.binocular.core.project.domain.ProjectId
import at.ac.inso.busy.binocular.core.project.domain.SourceId
import at.ac.inso.busy.binocular.core.project.domain.SourceRef
import java.time.Instant

fun aFact(
    source: SourceRef = SourceRef(ProjectId("P"), SourceId("backend-git")),
    entity: EntityKey = TestKey(EntityKind.ISSUE, "#1"),
    attribute: Attribute = CanonicalAttribute("title"),
    value: Value = Value.Text("x"),
    validFrom: Instant = Instant.parse("2026-11-03T09:12:00Z"),
    reportedOrObserved: ReportedOrObserved = ReportedOrObserved.Reported(ProviderStatementId("1")),
    indexingRun: IndexingRunId = IndexingRunId("R7"),
) = Fact(source, entity, attribute, value, validFrom, reportedOrObserved, indexingRun)
