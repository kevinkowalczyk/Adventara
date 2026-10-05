package de.htwsaar.stl.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import de.htwsaar.stl.adventara.achievement.bukkit.AchievementGui;
import de.htwsaar.stl.adventara.bukkit.gui.PaginatedMenu;
import org.bukkit.inventory.InventoryHolder;

@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class AchievementPresentationRulesTest {

    @ArchTest
    static final ArchRule achievementGuiShouldOnlyPresentData = noClasses()
            .that().haveFullyQualifiedName(AchievementGui.class.getName())
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.google.common.eventbus..", "..domain.service..", "..infrastructure.service..",
                    "..infrastructure.registry..", "..infrastructure.requirement..",
                    "..cache..", "..database..", "..persistence..")
            .because("achievement menus render snapshots rather than obtain data or handle events");

    @ArchTest
    static final ArchRule achievementGuiShouldUseExistingMenuContracts = classes()
            .that().haveFullyQualifiedName(AchievementGui.class.getName())
            .should().implement(InventoryHolder.class)
            .andShould().implement(PaginatedMenu.class);

    @ArchTest
    static final ArchRule achievementGuiShouldNotScheduleTasks = noClasses()
            .that().haveFullyQualifiedName(AchievementGui.class.getName())
            .should().dependOnClassesThat()
            .haveFullyQualifiedName("de.htwsaar.stl.adventara.PlatformTaskScheduler");
}
