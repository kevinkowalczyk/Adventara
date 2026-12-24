package io.github.kevinkowalczyk.adventara.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Guards the player-data lifecycle: features plug into it, it does not know them. */
@AnalyzeClasses(
        packages = LayerDependencyRulesTest.BASE_PACKAGE,
        importOptions = ImportOption.DoNotIncludeTests.class
)
class PlayerDataBoundaryRulesTest {

    private static final String BASE = LayerDependencyRulesTest.BASE_PACKAGE;
    private static final String PLAYER_DATA = BASE + ".playerdata";

    /**
     * Everything that belongs to a feature other than playerdata. The shared kernel and the
     * scheduler types in the root package are not features.
     */
    private static final DescribedPredicate<JavaClass> OTHER_FEATURES =
            DescribedPredicate.describe("another feature", type -> {
                String packageName = type.getPackageName();
                if (packageName.equals(BASE)) {
                    String name = type.getSimpleName();
                    return !name.equals("PlatformTaskScheduler") && !name.equals("TaskHandle");
                }
                return packageName.startsWith(BASE + ".")
                        && !packageName.startsWith(PLAYER_DATA)
                        && !packageName.startsWith(BASE + ".shared");
            });

    /** Lifecycle orchestration and implementations that only the composition root may wire. */
    private static final DescribedPredicate<JavaClass> PLAYER_DATA_INTERNALS =
            DescribedPredicate.describe("player-data lifecycle orchestration or implementations", type -> {
                String packageName = type.getPackageName();
                boolean sharedCoordinator = type.getSimpleName().equals("PlayerLoadCoordinator")
                        || type.getName().startsWith(PLAYER_DATA + ".lifecycle.PlayerLoadCoordinator$");
                return (packageName.startsWith(PLAYER_DATA + ".lifecycle") && !sharedCoordinator)
                        || packageName.startsWith(PLAYER_DATA + ".application.service")
                        || packageName.startsWith(PLAYER_DATA + ".scheduling")
                        || type.getSimpleName().endsWith("Impl");
            });

    @ArchTest
    static final ArchRule playerDataShouldNotDependOnOtherFeatures = noClasses()
            .that().resideInAPackage(PLAYER_DATA + "..")
            .should().dependOnClassesThat(OTHER_FEATURES)
            .because("features take part by implementing PlayerDataPart, PlayerLoadParticipant "
                    + "or PlayerSessionEndParticipant");

    @ArchTest
    static final ArchRule otherFeaturesShouldNotDriveThePlayerDataLifecycle = noClasses()
            .that().resideOutsideOfPackages(PLAYER_DATA + "..", BASE + ".bootstrap..",
                    BASE + ".shared.infrastructure.event..")
            .and().resideOutsideOfPackage(BASE)
            .should().dependOnClassesThat(PLAYER_DATA_INTERNALS.and(
                    DescribedPredicate.describe("in playerdata",
                            type -> type.getPackageName().startsWith(PLAYER_DATA))))
            .because("other features use player events, readiness, the part contract, the dirty "
                    + "cache and the login guard, not the lifecycle orchestration itself");
}
