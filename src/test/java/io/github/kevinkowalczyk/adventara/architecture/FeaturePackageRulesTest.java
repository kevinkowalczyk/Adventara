package io.github.kevinkowalczyk.adventara.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = FeaturePackageRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class FeaturePackageRulesTest {

    static final String BASE_PACKAGE = "io.github.kevinkowalczyk.adventara";

    @ArchTest
    static final ArchRule schedulerApiShouldUseOnlyPlatformIndependentTypes =
            classes()
                    .that()
                    .haveFullyQualifiedName(BASE_PACKAGE + ".PlatformTaskScheduler")
                    .or()
                    .haveFullyQualifiedName(BASE_PACKAGE + ".TaskHandle")
                    .should()
                    .onlyDependOnClassesThat(DescribedPredicate.describe("Java types or the platform-free TaskHandle",
                            dependency -> dependency.getPackageName().startsWith("java.")
                                    || dependency.getName().equals(BASE_PACKAGE + ".TaskHandle")))
                    .because("the execution port must stay independent of Minecraft and platform frameworks");

    @ArchTest
    static final ArchRule legacyTechnicalRootPackagesShouldBeEmpty =
            noClasses()
                    .should()
                    .resideInAnyPackage(
                            BASE_PACKAGE + ".minecraft..",
                            BASE_PACKAGE + ".events..",
                            BASE_PACKAGE + ".lifecycle..",
                            BASE_PACKAGE + ".progress..",
                            BASE_PACKAGE + ".rewards..",
                            BASE_PACKAGE + ".status.."
                    )
                    .because("feature-specific code belongs below its owning feature; "
                            + "shared Bukkit infrastructure belongs below platform.bukkit");

    @ArchTest
    static final ArchRule bukkitDependenciesShouldStayInBukkitAdapters =
            noClasses()
                    .that()
                    .resideOutsideOfPackages(
                            "..bukkit..",
                            BASE_PACKAGE + ".bootstrap..",
                            BASE_PACKAGE + ".minecraft.."
                    )
                    .and()
                    .doNotHaveSimpleName("Adventara")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.bukkit..",
                            "io.papermc.paper..",
                            "net.milkbowl.vault.."
                    )
                    .because("Bukkit, Paper and Vault are outbound platform details");

    @ArchTest
    static final ArchRule bukkitAdaptersShouldNotBeAccessedByFeatureCore =
            classes()
                    .that()
                    .resideInAPackage("..bukkit..")
                    .should()
                    .onlyBeAccessed()
                    .byAnyPackage(
                            "..bukkit..",
                            BASE_PACKAGE,
                            BASE_PACKAGE + ".bootstrap..",
                            BASE_PACKAGE + ".config.."
                    )
                    .allowEmptyShould(true)
                    .because("dependencies point from Bukkit adapters toward the feature core, never back");
}
