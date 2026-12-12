package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignActivatedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignUntrackedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.Optional;
import java.util.UUID;

/** Guards the public surface of the campaign feature after its ports-and-adapters migration. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class CampaignBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String CAMPAIGN = BASE + ".campaign";

    /** The pure guidance presenter is shared by the campaign and quest menus without a port. */
    private static final String GUIDANCE_PRESENTER = CAMPAIGN + ".application.service.CampaignGuidancePresenter";

    /**
     * Only {@code CampaignLog} creates the status and tracking events, so every change goes through the
     * aggregate's rules. Production classes are analysed; tests may build events freely.
     */
    private static final String CAMPAIGN_LOG = CAMPAIGN + ".domain.log.CampaignLog";

    /** Player load, save and shutdown still coordinate the campaign cache persistence. */
    private static final DescribedPredicate<JavaClass> LEGACY_PLAYER_DATA_PERSISTENCE =
            DescribedPredicate.describe("legacy campaign cache persistence service", type ->
                    type.getPackageName().startsWith(CAMPAIGN + ".infrastructure.log.persistence"));

    private static final DescribedPredicate<JavaClass> CAMPAIGN_INTERNALS =
            DescribedPredicate.describe("campaign application services, outbound ports or infrastructure",
                    type -> {
                        String packageName = type.getPackageName();
                        return packageName.equals(CAMPAIGN + ".application.port.outbound")
                                || packageName.startsWith(CAMPAIGN + ".infrastructure")
                                || (packageName.startsWith(CAMPAIGN + ".application.service")
                                        && !type.getName().equals(GUIDANCE_PRESENTER));
                    });

    @ArchTest
    static final ArchRule onlyCampaignLogCreatesAvailableEvents = onlyCampaignLogCreates(
            CampaignAvailableEvent.class, UUID.class, CampaignId.class);

    @ArchTest
    static final ArchRule onlyCampaignLogCreatesActivatedEvents = onlyCampaignLogCreates(
            CampaignActivatedEvent.class, UUID.class, CampaignId.class);

    @ArchTest
    static final ArchRule onlyCampaignLogCreatesCompletedEvents = onlyCampaignLogCreates(
            CampaignCompletedEvent.class, UUID.class, CampaignId.class);

    @ArchTest
    static final ArchRule onlyCampaignLogCreatesTrackingChangedEvents = onlyCampaignLogCreates(
            CampaignTrackingChangedEvent.class, UUID.class, Optional.class, CampaignId.class);

    @ArchTest
    static final ArchRule onlyCampaignLogCreatesUntrackedEvents = onlyCampaignLogCreates(
            CampaignUntrackedEvent.class, UUID.class, CampaignId.class);

    private static ArchRule onlyCampaignLogCreates(Class<?> event, Class<?>... constructorParameters) {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(CAMPAIGN_LOG)
                .should().callConstructor(event, constructorParameters)
                .because("campaign status events are recorded by CampaignLog, so transitions stay guarded");
    }

    @ArchTest
    static final ArchRule campaignApplicationShouldUseOnlyNeutralContracts = noClasses()
            .that().resideInAPackage(CAMPAIGN + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    CAMPAIGN + ".infrastructure..", CAMPAIGN + ".bukkit..",
                    "org.bukkit..", "io.papermc.paper..", "org.jooq..")
            .because("campaign use cases work on ports, the definition repository and domain values");

    @ArchTest
    static final ArchRule campaignMenusShouldOnlyUsePublicContracts = noClasses()
            .that().resideInAPackage(CAMPAIGN + ".bukkit..")
            .should().dependOnClassesThat(CAMPAIGN_INTERNALS)
            .because("the campaign menu reads state, definitions and guidance through public contracts");

    @ArchTest
    static final ArchRule otherFeaturesShouldUseCampaignThroughItsPublicSurface = noClasses()
            .that().resideOutsideOfPackages(CAMPAIGN + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..", BASE + ".playerdata..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(CAMPAIGN_INTERNALS)
            .because("other features use campaign inbound ports, application models, events and "
                    + "domain values, never the campaign cache or concrete services");

    @ArchTest
    static final ArchRule playerDataAndShutdownShouldOnlyUseLegacyCampaignPersistence = noClasses()
            .that().resideInAPackage(BASE + ".playerdata..")
            .or().resideInAPackage(BASE)
            .should().dependOnClassesThat(CAMPAIGN_INTERNALS.and(LEGACY_PLAYER_DATA_PERSISTENCE.negate()))
            .because("player load/save/unload and shutdown are the documented persistence exception");
}
