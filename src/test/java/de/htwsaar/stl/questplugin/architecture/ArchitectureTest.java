package de.htwsaar.stl.questplugin.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.stereotype.Service;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "de.htwsaar.stl.questplugin",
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
    static final ArchRule serviceNameMustEndWithImpl =
            classes()
                    .that()
                    .resideInAPackage("..service..")
                    .and()
                    .haveSimpleNameEndingWith("Impl")
                    .should()
                    .beAnnotatedWith(Service.class);
}
