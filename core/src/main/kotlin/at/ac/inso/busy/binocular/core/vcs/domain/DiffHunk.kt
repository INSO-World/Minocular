package at.ac.inso.busy.binocular.core.vcs.domain

/**
 * The four numbers of a `git diff` hunk header, such as the `1,3` and the `1,4` of `@@ -1,3 +1,4 @@`;
 * each number is at least 0.
 */
data class DiffHunk(
    val oldStart: Int,
    val oldLines: Int,
    val newStart: Int,
    val newLines: Int,
) {
    init {
        require(oldStart >= 0) { "oldStart must not be negative" }
        require(oldLines >= 0) { "oldLines must not be negative" }
        require(newStart >= 0) { "newStart must not be negative" }
        require(newLines >= 0) { "newLines must not be negative" }
    }
}
