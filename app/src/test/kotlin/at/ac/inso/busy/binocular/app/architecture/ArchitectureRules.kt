package at.ac.inso.busy.binocular.app.architecture

import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.domain.JavaMethod
import com.tngtech.archunit.core.domain.JavaModifier
import com.tngtech.archunit.lang.ArchCondition
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.ConditionEvents
import com.tngtech.archunit.lang.SimpleConditionEvent
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.GeneralCodingRules.ACCESS_STANDARD_STREAMS
import com.tngtech.archunit.library.GeneralCodingRules.USE_JAVA_UTIL_LOGGING
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices
import java.time.Clock
import java.time.Instant

/**
 * The rules of core/README.md, section "Rules inside `core`", and of modules.md, section
 * "Package names", for the classes below [root]. Tests pass a fixture root to prove that each rule fires.
 */
class ArchitectureRules(
    private val root: String,
    private val domainAreas: Set<String>,
) {
    private val core = "$root.core"
    private val layers = listOf("domain", "application.port.inbound", "application.port.outbound", "application.usecase")

    /** Every rule, by the number of its rule in core/README.md or modules.md. */
    val all: Map<String, ArchRule> by lazy {
        mapOf(
            "core 1: domain does not depend on application" to domainIndependentOfApplication(),
            "core 2: ports are interfaces" to portsAreInterfaces(),
            "core 2: port signatures use domain types" to portSignaturesUseDomainTypes(),
            "core 3: an inbound port has one public method" to inboundPortsHaveOneMethod(),
            "core 3: a use case implements the inbound port of its name" to useCasesImplementTheirPort(),
            "core 3: only app uses a use case class" to onlyAppUsesUseCaseClasses(),
            "core 5: time comes from an injected Clock" to timeComesFromClock(),
            "core 6: points in time are java.time.Instant" to pointsInTimeAreInstants(),
            "core 7: core does not log" to coreDoesNotLog(),
            "core 8: no cycles between domain areas" to noCyclesBetweenDomainAreas(),
            "core 8: project depends on no other domain area" to projectIsTheBase(),
            "core 8: recording depends only on project" to recordingDependsOnlyOnProject(),
            "packages 2: core packages are <domain area>.<layer>" to corePackagesAreAreaAndLayer(),
        )
    }

    private fun domainIndependentOfApplication() =
        noClasses()
            .that()
            .resideInAPackage("$core.*.domain..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("$core.*.application..")

    // Kotlin compiles the default methods of an interface into a nested class DefaultImpls.
    private fun portsAreInterfaces() =
        classes()
            .that()
            .resideInAPackage("$core.*.application.port..")
            .and()
            .haveSimpleNameNotEndingWith("DefaultImpls")
            .should()
            .beInterfaces()

    private fun portSignaturesUseDomainTypes() =
        methods()
            .that()
            .areDeclaredInClassesThat()
            .resideInAPackage("$core.*.application.port..")
            .should(useOnlyDomainOrPlatformTypes())

    private fun inboundPortsHaveOneMethod() =
        classes()
            .that()
            .resideInAPackage("$core.*.application.port.inbound..")
            .and()
            .areInterfaces()
            .should(haveExactlyOnePublicMethod())

    private fun useCasesImplementTheirPort() =
        classes()
            .that()
            .resideInAPackage("$core.*.application.usecase..")
            .and()
            .areTopLevelClasses()
            .should(implementTheInboundPortOfTheirName())

    private fun onlyAppUsesUseCaseClasses() =
        noClasses()
            .that()
            .resideOutsideOfPackages("$core..", "$root.app..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("$core.*.application.usecase..")

    private fun timeComesFromClock() =
        noClasses()
            .that()
            .resideInAPackage("$core..")
            .should()
            .callMethod(Instant::class.java, "now")
            .orShould()
            .callMethod(Clock::class.java, "systemUTC")
            .orShould()
            .callMethod(Clock::class.java, "systemDefaultZone")
            .orShould()
            .callMethod(System::class.java, "currentTimeMillis")

    private fun pointsInTimeAreInstants() =
        noClasses()
            .that()
            .resideInAPackage("$core..")
            .should()
            .dependOnClassesThat()
            .haveFullyQualifiedName("java.util.Date")
            .orShould()
            .dependOnClassesThat()
            .haveFullyQualifiedName("java.time.LocalDateTime")
            .orShould()
            .dependOnClassesThat()
            .haveFullyQualifiedName("java.time.ZonedDateTime")
            .orShould()
            .dependOnClassesThat()
            .haveFullyQualifiedName("java.time.OffsetDateTime")
            .orShould()
            .dependOnClassesThat()
            .haveFullyQualifiedName("kotlin.time.Instant")

    private fun coreDoesNotLog() =
        noClasses()
            .that()
            .resideInAPackage("$core..")
            .should(ACCESS_STANDARD_STREAMS)
            .orShould(USE_JAVA_UTIL_LOGGING)

    private fun noCyclesBetweenDomainAreas() = slices().matching("$core.(*)..").should().beFreeOfCycles()

    private fun projectIsTheBase() =
        noClasses()
            .that()
            .resideInAPackage("$core.project..")
            .should()
            .dependOnClassesThat(resideInAPackage("$core..").and(not(resideInAPackage("$core.project.."))))

    private fun recordingDependsOnlyOnProject() =
        noClasses()
            .that()
            .resideInAPackage("$core.recording..")
            .should()
            .dependOnClassesThat(
                resideInAPackage("$core..")
                    .and(not(resideInAPackage("$core.recording..")))
                    .and(not(resideInAPackage("$core.project.."))),
            )

    private fun corePackagesAreAreaAndLayer() = classes().that().resideInAPackage("$core..").should(resideInADomainAreaAndLayer())

    private fun resideInADomainAreaAndLayer() =
        object : ArchCondition<JavaClass>("reside in $core.<domain area>.<layer>") {
            override fun check(
                item: JavaClass,
                events: ConditionEvents
            ) {
                val rest = item.packageName.removePrefix("$core.")
                val area = rest.substringBefore('.')
                val layer = rest.substringAfter('.', "")
                val ok = area in domainAreas && layers.any { layer == it || layer.startsWith("$it.") }
                events.add(SimpleConditionEvent(item, ok, "${item.name} is not in $core.<domain area>.<layer>"))
            }
        }

    private fun useOnlyDomainOrPlatformTypes() =
        object : ArchCondition<JavaMethod>("use only domain, Kotlin or Java types") {
            private val domainPackage = Regex("^${Regex.escape(core)}\\.[a-z]+\\.domain(\\..*)?$")

            override fun check(
                item: JavaMethod,
                events: ConditionEvents
            ) {
                (item.parameterTypes + item.returnType)
                    .flatMap { it.allInvolvedRawTypes }
                    .map { it.baseComponentType }
                    // Object, because a bare kotlin.Result, which ADR 0007 bans, is java.lang.Object in the bytecode of a signature.
                    .filterNot {
                        it.isPrimitive ||
                            (it.packageName.startsWith("java.") && it.name != "java.lang.Object") ||
                            it.name == "kotlin.Unit" ||
                            it.packageName.startsWith("kotlin.")
                    }.filterNot { domainPackage.matches(it.packageName) }
                    .forEach { events.add(SimpleConditionEvent.violated(item, "${item.fullName} uses ${it.name}")) }
            }
        }

    private fun haveExactlyOnePublicMethod() =
        object : ArchCondition<JavaClass>("have exactly one public method") {
            override fun check(
                item: JavaClass,
                events: ConditionEvents
            ) {
                val count = item.methods.count { JavaModifier.PUBLIC in it.modifiers }
                events.add(SimpleConditionEvent(item, count == 1, "${item.name} has $count public methods"))
            }
        }

    private fun implementTheInboundPortOfTheirName() =
        object : ArchCondition<JavaClass>("be named <inbound port>UseCase and implement that inbound port") {
            override fun check(
                item: JavaClass,
                events: ConditionEvents
            ) {
                val port = item.simpleName.removeSuffix("UseCase")
                val ok =
                    item.simpleName.endsWith("UseCase") &&
                        item.interfaces.any {
                            it.toErasure().simpleName == port &&
                                it.toErasure().packageName.endsWith(".application.port.inbound")
                        }
                events.add(SimpleConditionEvent(item, ok, "${item.name} does not implement an inbound port $port"))
            }
        }
}
