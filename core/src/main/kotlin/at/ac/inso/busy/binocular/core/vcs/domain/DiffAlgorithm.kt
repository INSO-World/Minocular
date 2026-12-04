package at.ac.inso.busy.binocular.core.vcs.domain

/** The algorithm that computes the diff hunks of a File change: `histogram` or `myers`. */
enum class DiffAlgorithm { HISTOGRAM, MYERS }
