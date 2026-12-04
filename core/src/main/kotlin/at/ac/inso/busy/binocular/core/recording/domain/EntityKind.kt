package at.ac.inso.busy.binocular.core.recording.domain

/** The kind of an entity, such as Commit, Issue or Provider event. */
enum class EntityKind {
    COMMIT,
    ACCOUNT,
    FILE,
    FILE_CHANGE,
    BLOB,
    BRANCH,
    TAG,
    ISSUE,
    CHANGE_REQUEST,
    NOTE,
    PIPELINE_RUN,
    PIPELINE_JOB,
    TEST_CASE,
    TEST_RESULT,
    QUALITY_ANALYSIS,
    MILESTONE,
    SPRINT,
    LABEL,
    PROVIDER_EVENT,
    EXTERNAL_REFERENCE,
}
