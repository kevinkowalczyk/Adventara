package io.github.kevinkowalczyk.adventara.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "io.github.kevinkowalczyk.adventara",
        importOptions = ImportOption.DoNotIncludeTests.class
)
public class ArchitectureTest {

    @ArchTest
    static final ArchRule daoShouldNotDependOnService =
            noClasses()
                    .that()
                    .resideInAPackage("..database..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage("..service..");

    @ArchTest
    static final ArchRule serviceShouldNotDependOnBukkit =
            noClasses()
                    .that()
                    .resideInAPackage("..service..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.bukkit..",
                            "io.papermc.paper.."
                            );

    @ArchTest
    static final ArchRule applicationServicesShouldNotUseImplSuffix =
            noClasses()
                    .that()
                    .resideInAPackage("..application.service..")
                    .should()
                    .haveSimpleNameEndingWith("Impl")
                    .because("use-case implementations are named after their port with a Service suffix");
}
