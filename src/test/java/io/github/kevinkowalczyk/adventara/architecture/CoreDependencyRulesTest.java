package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import java.util.List;

/**
 * Lists everything the core of a feature may use, so a new library cannot slip in unnoticed. The core is every
 * {@code domain} and {@code application} package. {@link LayerDependencyRulesTest} narrows this further, for
 * example by forbidding {@code java.sql}.
 */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class CoreDependencyRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String TRACKED_CHUNK = BASE + ".blocktracker.domain.TrackedChunk";

    /** Lombok leaves no trace in the bytecode except the SLF4J logger that {@code @Slf4j} generates. */
    private static final DescribedPredicate<JavaClass> JAVA_AND_LOMBOK =
            inPackages("Java, Lombok", "java..", "lombok..", "org.slf4j");

    /** A bean that needs cleanup implements {@link AutoCloseable}, which Spring closes like {@code @PreDestroy}. */
    private static final DescribedPredicate<JavaClass> SPRING = inPackages("Spring", "org.springframework..");

    private static final DescribedPredicate<JavaClass> OWN_DOMAIN =
            inPackages("the domain", BASE + "..domain..")
                    .or(named("DebuggableEvent", BASE + ".debug.DebuggableEvent"));

    /** The types outside the core packages are free of platform code. */
    private static final DescribedPredicate<JavaClass> OWN_APPLICATION =
            inPackages("the application", BASE + "..application..")
                    .or(named("the shared root types", BASE + ".PlatformTaskScheduler", BASE + ".TaskHandle",
                            BASE + ".GuiTextFormat"))
                    .or(inPackages("the player data lifecycle", BASE + ".playerdata.lifecycle"));

    @ArchTest
    static final ArchRule domainShouldOnlyUseAllowedPackages = classes()
            .that().resideInAPackage(BASE + "..domain..")
            .and().doNotHaveFullyQualifiedName(TRACKED_CHUNK)
            .should().onlyDependOnClassesThat(JAVA_AND_LOMBOK.or(OWN_DOMAIN))
            .because("the domain needs nothing but Java; extend the list only on purpose");

    @ArchTest
    static final ArchRule applicationShouldOnlyUseAllowedPackages = classes()
            .that().resideInAPackage(BASE + "..application..")
            .should().onlyDependOnClassesThat(JAVA_AND_LOMBOK.or(SPRING).or(OWN_DOMAIN).or(OWN_APPLICATION))
            .because("use cases are independent of external libraries; extend the list only on purpose");

    @ArchTest
    static final ArchRule trackedChunkMayAlsoUsePrimitiveSets = classes()
            .that().haveFullyQualifiedName(TRACKED_CHUNK)
            .should().onlyDependOnClassesThat(JAVA_AND_LOMBOK.or(OWN_DOMAIN)
                    .or(inPackages("fastutil", "it.unimi.dsi.fastutil.ints")))
            .because("a tracker for every loaded chunk stores its blocks as primitive ints");

    private static DescribedPredicate<JavaClass> inPackages(String description, String... packages) {
        DescribedPredicate<JavaClass> inPackage = JavaClass.Predicates.resideInAnyPackage(packages);
        return DescribedPredicate.describe(description, type ->
                type.getBaseComponentType().isPrimitive() || inPackage.test(type.getBaseComponentType()));
    }

    private static DescribedPredicate<JavaClass> named(String description, String... classNames) {
        return DescribedPredicate.describe(description, type ->
                List.of(classNames).contains(type.getBaseComponentType().getName()));
    }
}
