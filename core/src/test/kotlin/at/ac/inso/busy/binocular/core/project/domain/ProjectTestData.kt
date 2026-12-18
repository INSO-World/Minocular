package at.ac.inso.busy.binocular.core.project.domain

fun aSource(
    id: String = "backend-git",
    kind: SourceKind = SourceKind.VCS,
    providerInstance: ProviderInstance =
        when (kind) {
            SourceKind.VCS -> ProviderInstance.GIT
            SourceKind.ITS -> ProviderInstance(Provider.GITHUB, "github.com")
            SourceKind.CI -> ProviderInstance(Provider.GITLAB, "gitlab.com")
        },
    projectId: ProjectId = ProjectId("P"),
) = Source(SourceId(id), projectId, kind, providerInstance, "https://example.org/$id")

fun aProject(
    sources: List<Source> = listOf(aSource()),
    id: ProjectId = ProjectId("P"),
) = Project(id, sources)
