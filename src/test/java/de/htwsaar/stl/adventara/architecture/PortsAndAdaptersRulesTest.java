package de.htwsaar.stl.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import org.springframework.stereotype.Service;

/** Guards application-owned contracts and the direction of adapter dependencies. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class PortsAndAdaptersRulesTest {

    private static final DescribedPredicate<JavaClass> APPLICATION_PORTS =
            new DescribedPredicate<>("application port contracts") {
                @Override
                public boolean test(JavaClass type) {
                    return isPort(type) && !type.getSimpleName().equals("package-info");
                }
            };

    private static final DescribedPredicate<JavaClass> IMPLEMENT_PORT =
            new DescribedPredicate<>("implement an application port") {
                @Override
                public boolean test(JavaClass type) {
                    return type.getAllRawInterfaces().stream()
                            .anyMatch(PortsAndAdaptersRulesTest::isPort);
                }
            };

    private static final DescribedPredicate<JavaClass> USE_PORT =
            new DescribedPredicate<>("use an application port") {
                @Override
                public boolean test(JavaClass type) {
                    return type.getDirectDependenciesFromSelf().stream()
                            .anyMatch(dependency -> isPort(dependency.getTargetClass()));
                }
            };

    @ArchTest
    static final ArchRule portsShouldBePublicInterfaces = classes()
            .that(APPLICATION_PORTS)
            .should().beInterfaces()
            .andShould().bePublic();

    @ArchTest
    static final ArchRule namedPortsShouldBelongToTheApplication = classes()
            .that().areInterfaces()
            .and().haveNameMatching(".*(Port|Gateway)")
            .should().resideInAPackage("..application.port..");

    @ArchTest
    static final ArchRule portsShouldUseNeutralContracts = noClasses()
            .that(APPLICATION_PORTS)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.bukkit..", "io.papermc.paper..", "net.milkbowl.vault..",
                    "net.kyori.adventure..", "org.jooq..", "java.sql..", "javax.sql..",
                    "org.springframework..", "com.google.common.eventbus..",
                    "..bukkit..", "..infrastructure..", "..cache..", "..database..")
            .because("port signatures, including generic arguments, expose neutral data");

    @ArchTest
    static final ArchRule portImplementationsShouldBeAdapters = classes()
            .that().areNotInterfaces()
            .and(IMPLEMENT_PORT)
            .should().resideInAnyPackage("..bukkit.adapter..", "..infrastructure..")
            .because("the application owns the contract and outbound adapters implement it");

    @ArchTest
    static final ArchRule portCoordinationShouldBelongToTheApplication = classes()
            .that().areAnnotatedWith(Service.class)
            .and(USE_PORT)
            .and(IMPLEMENT_PORT.negate())
            .should().resideInAPackage("..application..")
            .because("services coordinating outbound ports are application use cases");

    @ArchTest
    static final ArchRule applicationsShouldPublishThroughAnEventPort = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("com.google.common.eventbus..")
            .because("infrastructure owns event transport and preserves synchronous semantics");

    @ArchTest
    static final ArchRule portsShouldNotDependOnServiceOrchestration = noClasses()
            .that(APPLICATION_PORTS)
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Service")
            .because("outbound contracts describe capabilities, not their calling use cases");

    @ArchTest
    static final ArchRule adaptersShouldNotDependOnConcreteApplicationServices = noClasses()
            .that().resideInAnyPackage("..bukkit.adapter..", "..infrastructure.adapter..")
            .should().dependOnClassesThat().areAnnotatedWith(Service.class)
            .because("adapter code uses contracts rather than concrete service orchestration");

    @ArchTest
    static final ArchRule applicationsShouldNotDispatchPlatformWork = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat()
            .haveFullyQualifiedName(PlatformTaskScheduler.class.getName())
            .because("platform adapters own player and region dispatch");

    /** Matches the port package segment without accidentally including similarly named packages. */
    private static boolean isPort(JavaClass type) {
        return type.getPackageName().endsWith(".application.port")
                || type.getPackageName().contains(".application.port.");
    }
}
