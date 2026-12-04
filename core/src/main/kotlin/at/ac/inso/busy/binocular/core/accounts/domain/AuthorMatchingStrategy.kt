package at.ac.inso.busy.binocular.core.accounts.domain

/** Matches a Commit author, whose name and email may each be empty, to a git Account: `accounts.md`, "Accounts and the attributes that point at a person". */
fun interface AuthorMatchingStrategy {
    fun gitAccount(
        authorName: String,
        authorEmail: String
    ): Account.Key
}
