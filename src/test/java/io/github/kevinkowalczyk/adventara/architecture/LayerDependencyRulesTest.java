package io.github.kevinkowalczyk.adventara.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class LayerDependencyRulesTest {

    static final String BASE_PACKAGE = "io.github.kevinkowalczyk.adventara";

    @ArchTest
    static final ArchRule featureCoreShouldBeFrameworkIndependent =
            noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.bukkit..",
                            "io.papermc.paper..",
                            "net.milkbowl.vault..",
                            "org.jooq..",
                            "org.springframework..",
                            "net.kyori.adventure..",
                            "java.sql..",
                            "javax.sql..",
                            "..infrastructure..",
                            "..bukkit..",
                            "..application..",
                            "..cache..",
                            "..database..",
                            "..persistence.."
                    )
                    .because("domain packages form the framework-independent feature core");

    @ArchTest
    static final ArchRule applicationShouldNotDependOnPlatformAdapters =
            noClasses()
                    .that().resideInAPackage("..application..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.bukkit..", "io.papermc.paper..", "net.milkbowl.vault..",
                            "net.kyori.adventure..", "org.jooq..", "java.sql..", "javax.sql..",
                            "..bukkit..", "..infrastructure..")
                    .because("applications use neutral contracts, not concrete platform adapters");

    @ArchTest
    static final ArchRule questTargetRecognitionShouldNotDependOnSkills =
            noClasses()
                    .that().resideInAPackage("..quest.application..")
                    .should().dependOnClassesThat().resideInAPackage("..skills..")
                    .because("quest target recognition is independent of skill rewards");

    @ArchTest
    static final ArchRule skillRewardRecognitionShouldNotDependOnQuests =
            noClasses()
                    .that().resideInAPackage("..skills.application..")
                    .should().dependOnClassesThat().resideInAPackage("..quest..")
                    .because("skill rewards are independent of quest targets");

    @ArchTest
    static final ArchRule databaseAdaptersShouldNotDependOnHigherLayers =
            noClasses()
                    .that()
                    .resideInAPackage("..database..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "..bukkit..",
                            "..cache..",
                            "..lifecycle..",
                            "..service.."
                    )
                    .because("database adapters persist data but do not orchestrate application behavior");

    @ArchTest
    static final ArchRule cachesShouldNotDependOnDatabaseOrApplicationServices =
            noClasses()
                    .that()
                    .resideInAPackage("..cache..")
                    .and()
                    .resideOutsideOfPackage("..cache.persistence..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "..bukkit..",
                            "..database..",
                            "..lifecycle..",
                            "..service.."
                    )
                    .because("a cache stores feature state and must not orchestrate or persist it");

    @ArchTest
    static final ArchRule persistenceShouldNotDependOnBukkitOrApplicationServices =
            noClasses()
                    .that()
                    .resideInAnyPackage(
                            "..persistence..",
                            "..database.."
                    )
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.bukkit..",
                            "io.papermc.paper..",
                            "..bukkit..",
                            "..lifecycle..",
                            "..service.."
                    )
                    .because("persistence is an outbound adapter below the application layer");

    @ArchTest
    static final ArchRule featureDomainsShouldBeFreeOfCycles =
            slices()
                    .matching(BASE_PACKAGE + ".(*).domain..")
                    .namingSlices("$1")
                    .should()
                    .beFreeOfCycles()
                    .because("feature domains need an acyclic dependency direction");
}
