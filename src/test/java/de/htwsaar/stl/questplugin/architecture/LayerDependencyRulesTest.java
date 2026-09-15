package de.htwsaar.stl.questplugin.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class LayerDependencyRulesTest {

    static final String BASE_PACKAGE = "de.htwsaar.stl.questplugin";

//    @ArchTest
//    static final ArchRule featureCoreShouldBeFrameworkIndependent =
//            noClasses()
//                    .that()
//                    .resideInAnyPackage(
//                            "..domain..",
//                            "..model.."
//                    )
//                    .should()
//                    .dependOnClassesThat()
//                    .resideInAnyPackage(
//                            "org.bukkit..",
//                            "io.papermc.paper..",
//                            "net.milkbowl.vault..",
//                            "org.jooq..",
//                            "org.springframework..",
//                            "..bukkit..",
//                            "..cache..",
//                            "..database..",
//                            "..persistence.."
//                    )
//                    .because("domain and model packages form the framework-independent feature core");
//
//    @ArchTest
//    static final ArchRule databaseAdaptersShouldNotDependOnHigherLayers =
//            noClasses()
//                    .that()
//                    .resideInAPackage("..database..")
//                    .should()
//                    .dependOnClassesThat()
//                    .resideInAnyPackage(
//                            "..bukkit..",
//                            "..cache..",
//                            "..lifecycle..",
//                            "..persistence..",
//                            "..service.."
//                    )
//                    .because("database adapters persist data but do not orchestrate application behavior");
//
//    @ArchTest
//    static final ArchRule cachesShouldNotDependOnDatabaseOrApplicationServices =
//            noClasses()
//                    .that()
//                    .resideInAPackage("..cache..")
//                    .and()
//                    .resideOutsideOfPackage("..cache.persistence..")
//                    .should()
//                    .dependOnClassesThat()
//                    .resideInAnyPackage(
//                            "..bukkit..",
//                            "..database..",
//                            "..lifecycle..",
//                            "..service.."
//                    )
//                    .because("a cache stores feature state and must not orchestrate or persist it");
//
//    @ArchTest
//    static final ArchRule persistenceShouldNotDependOnBukkitOrApplicationServices =
//            noClasses()
//                    .that()
//                    .resideInAnyPackage(
//                            "..persistence..",
//                            "..database.."
//                    )
//                    .should()
//                    .dependOnClassesThat()
//                    .resideInAnyPackage(
//                            "org.bukkit..",
//                            "io.papermc.paper..",
//                            "..bukkit..",
//                            "..lifecycle..",
//                            "..service.."
//                    )
//                    .because("persistence is an outbound adapter below the application layer");
//
//    @ArchTest
//    static final ArchRule topLevelFeaturesShouldBeFreeOfCycles =
//            slices()
//                    .matching(BASE_PACKAGE + ".(*)..")
//                    .namingSlices("$1")
//                    .should()
//                    .beFreeOfCycles()
//                    .because("feature-first packages still need an acyclic dependency direction");
}
