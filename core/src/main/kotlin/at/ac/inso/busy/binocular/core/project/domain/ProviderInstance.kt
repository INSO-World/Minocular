package at.ac.inso.busy.binocular.core.project.domain

/** One Provider at one host. git has no host, so every git Source of one installation shares one instance. */
data class ProviderInstance(
    val provider: Provider,
    val host: String?
) {
    init {
        require((host == null) == (provider == Provider.GIT)) {
            "git has no host and every other Provider has one: provider=${provider.name}, host=$host"
        }
        require(host == null || host.isNotBlank()) { "host must not be blank" }
    }

    companion object {
        val GIT = ProviderInstance(Provider.GIT, null)
    }
}
