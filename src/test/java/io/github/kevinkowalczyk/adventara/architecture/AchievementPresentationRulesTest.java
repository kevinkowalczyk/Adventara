package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.AchievementMenu;
import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import org.bukkit.inventory.InventoryHolder;

@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class AchievementPresentationRulesTest {

    @ArchTest
    static final ArchRule achievementMenuShouldOnlyPresentData = noClasses()
            .that().haveFullyQualifiedName(AchievementMenu.class.getName())
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.google.common.eventbus..", "..domain.service..", "..infrastructure.service..",
                    "..infrastructure.registry..", "..infrastructure.requirement..",
                    "..cache..", "..database..", "..persistence..",
                    "..application.port..")
            .because("achievement menus render snapshots rather than obtain data or handle events");

    @ArchTest
    static final ArchRule achievementMenuShouldUseExistingMenuContracts = classes()
            .that().haveFullyQualifiedName(AchievementMenu.class.getName())
            .should().implement(InventoryHolder.class)
            .andShould().beAssignableTo(AdventaraMenu.class);

    @ArchTest
    static final ArchRule achievementMenuShouldNotScheduleTasks = noClasses()
            .that().haveFullyQualifiedName(AchievementMenu.class.getName())
            .should().dependOnClassesThat()
            .haveFullyQualifiedName("io.github.kevinkowalczyk.adventara.PlatformTaskScheduler");
}
