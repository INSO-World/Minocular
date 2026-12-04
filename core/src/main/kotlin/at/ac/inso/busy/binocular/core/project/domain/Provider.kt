package at.ac.inso.busy.binocular.core.project.domain

/**
 * The sort of external system a Source talks to.
 * A new Provider adds one value here (ADR 0002, amendment "Provider list").
 */
enum class Provider { GIT, GITHUB, GITLAB }
