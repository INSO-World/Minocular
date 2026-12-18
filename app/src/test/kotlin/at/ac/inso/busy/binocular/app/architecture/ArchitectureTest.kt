package at.ac.inso.busy.binocular.app.architecture

import com.tngtech.archunit.core.importer.ClassFileImporter
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.readText
import kotlin.test.assertEquals

/**
 * Proves the rules of core/README.md, section "Rules inside `core`", and of modules.md, section "Package names",
 * against the compiled main classes of every Maven module.
 * The classes are read from each module's `target/classes`, so the whole reactor must be compiled first.
 */
class ArchitectureTest {
    private val modules: List<Module> = modulesOf(repoRoot).filter { it.dir.resolve("src/main").isDirectory() }

    @Test
    fun `every module with main sources is compiled`() {
        val missing = modules.filterNot { it.classes.isDirectory() }.map { it.path }

        assertEquals(emptyList(), missing, "Compile the whole reactor first (mvn test); no target/classes in $missing")
    }

    @Test
    fun `every class resides in the package of its module`() {
        val wrong =
            modules.filter { it.classes.isDirectory() }.flatMap { module ->
                ClassFileImporter()
                    .importPath(module.classes)
                    .filterNot { it.packageName == module.rootPackage || it.packageName.startsWith("${module.rootPackage}.") }
                    .map { "${it.name} in ${module.path}" }
            }

        assertEquals(emptyList(), wrong, "modules.md, \"Package names\", rule 1: $wrong")
    }

    @TestFactory
    fun `the rules inside core hold`(): List<DynamicTest> {
        val classes = ClassFileImporter().importPaths(modules.map { it.classes }.filter { it.isDirectory() })

        // shortcut: allowEmptyShould while a rule has no class to check; drop it once every rule has classes to check.
        return ArchitectureRules(ROOT, domainAreas(repoRoot)).all.map { (name, rule) ->
            DynamicTest.dynamicTest(name) { rule.allowEmptyShould(true).check(classes) }
        }
    }

    private data class Module(
        val path: String,
        val dir: Path
    ) {
        val classes: Path = dir.resolve("target/classes")

        // core-testkit is the one exception: a package name cannot contain a hyphen.
        val rootPackage = "$ROOT." + if (path == "core-testkit") "testkit" else path.replace('/', '.')
    }

    companion object {
        private const val ROOT = "at.ac.inso.busy.binocular"
        private val MODULE = Regex("<module>([^<]+)</module>")
        private val DOMAIN_AREA = Regex("""\[`([a-z]+)`]\(\1\.md\)""")

        /** Surefire runs in the module directory `app`, one level below the repository root. */
        val repoRoot: Path = Path("").toAbsolutePath().parent

        /** The modules the poms declare, recursively: the poms are the single source of truth (modules.md). */
        private fun modulesOf(
            root: Path,
            dir: Path = root
        ): List<Module> =
            MODULE
                .findAll(dir.resolve("pom.xml").readText())
                .flatMap { match ->
                    val child = dir.resolve(match.groupValues[1])
                    // invariantSeparatorsPathString: the module path uses '/' on every OS, as rootPackage expects.
                    listOf(Module(root.relativize(child).invariantSeparatorsPathString, child)) + modulesOf(root, child)
                }.toList()

        /** The domain areas of the catalog in docs/architecture/domains/README.md, the single home of the list. */
        fun domainAreas(root: Path): Set<String> =
            DOMAIN_AREA
                .findAll(Files.readString(root.resolve("docs/architecture/domains/README.md")))
                .map { it.groupValues[1] }
                .toSet()
                .also { check(it.isNotEmpty()) { "No domain area found in docs/architecture/domains/README.md" } }
    }
}
