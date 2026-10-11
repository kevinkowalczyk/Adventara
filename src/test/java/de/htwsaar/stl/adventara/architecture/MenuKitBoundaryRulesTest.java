package de.htwsaar.stl.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Keeps the shared menu kit independent of the features that plug into it. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class MenuKitBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;

    private static final String[] FEATURES = {
            BASE + ".achievement..", BASE + ".blocktracker..", BASE + ".campaign..",
            BASE + ".delivery..", BASE + ".dialogue..", BASE + ".encounters..",
            BASE + ".exploration..", BASE + ".gameplay..", BASE + ".notification..",
            BASE + ".npc..", BASE + ".playerdata..", BASE + ".quest..", BASE + ".skills.."};

    @ArchTest
    static final ArchRule menuKitShouldNotKnowAnyFeature = noClasses()
            .that().resideInAPackage(BASE + ".bukkit.gui..")
            .should().dependOnClassesThat().resideInAnyPackage(FEATURES)
            .because("features plug their menus into the kit through MenuOpener and "
                    + "HubBannerProvider; the hub and tabs only know menu targets");

    @ArchTest
    static final ArchRule loreModelShouldBePlatformFree = noClasses()
            .that().resideInAPackage(BASE + ".bukkit.gui.lore..")
            .and().doNotHaveSimpleName("LoreRenderer")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.bukkit..", "io.papermc..", "net.kyori..")
            .because("tooltips are built and unit-tested as plain data; only the renderer "
                    + "creates components");

    @ArchTest
    static final ArchRule questAndCampaignCardsShouldBePlatformFree = noClasses()
            .that().resideInAnyPackage(
                    BASE + ".quest.bukkit.menu.card..", BASE + ".campaign.bukkit.menu.card..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.bukkit..", "io.papermc..", "net.kyori..")
            .because("cards use plain data and string icon keys; only menus resolve platform items");
}
