package at.ac.inso.busy.binocular.core.vcs.domain

/** The hash in lowercase, as git writes it: a second spelling would be a second key of one Commit or Blob. */
internal fun gitHash(hash: String): String =
    hash.lowercase().also { lower ->
        require(lower.isNotEmpty() && lower.all { it in '0'..'9' || it in 'a'..'f' }) { "hash must be hexadecimal digits: $hash" }
    }
