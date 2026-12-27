package io.github.kevinkowalczyk.adventara;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.WorldCatalog;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaFile;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueMovementLock;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialoguePresenter;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DslContexts;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.FakeDialogueMovementLock;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDialoguePresenter;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.AchievementLoader;
import io.github.kevinkowalczyk.adventara.bootstrap.config.AppConfig;
import io.github.kevinkowalczyk.adventara.bootstrap.config.ExecutorsConfig;
import io.github.kevinkowalczyk.adventara.bootstrap.config.ScheduledExecutorConfig;
import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterDefinitionRegistrar;
import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcPresentationPort;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader.NpcLoader;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationDeliveryResult;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.CampaignNotificationScheduler;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.GuidanceNotificationOutput;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.NotificationSender;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.NotificationCoordinator;
import io.github.kevinkowalczyk.adventara.gameplay.domain.GameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.PlayerPositionSource;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CraftableItemCatalog;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.EconomyRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.InventoryRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemTypeCatalog;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader.RewardsFile;
import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectResult;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.PassiveEffectPort;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.definition.AbilityConfigLoader;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.definition.ExperienceCurveConfigLoader;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.testsupport.TestInventoryRewardPort;
import io.github.kevinkowalczyk.adventara.testsupport.TestNpcPresentationPort;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.TestRewardItemTypeCatalog;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import java.util.stream.Stream;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.greenrobot.eventbus.EventBus;
import org.jooq.DSLContext;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration
@ComponentScan(
        basePackages = "io.github.kevinkowalczyk.adventara",
        excludeFilters = {
                @ComponentScan.Filter(
                        type = FilterType.ASSIGNABLE_TYPE,
                        classes = {AppConfig.class, ExecutorsConfig.class, ScheduledExecutorConfig.class, DatabaseWorker.class}
                ),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "io\\.github\\.kevinkowalczyk\\.adventara\\.minecraft\\..*"
                ),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = ".*\\.bukkit(\\..*)?"
                ),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "io\\.github\\.kevinkowalczyk\\.adventara\\.blocktracker\\..*?"
                )
        }
)
public class TestConfig {

    @Bean
    public NotificationSender notificationSender() {
        return (playerId, notification) -> NotificationDeliveryResult.DELIVERED;
    }

    @Bean
    public DialoguePresenter dialoguePresenter() {
        return new RecordingDialoguePresenter();
    }

    @Bean
    public DialogueMovementLock dialogueMovementLock() {
        return new FakeDialogueMovementLock();
    }

    @Bean
    public NpcQuestMenuPort npcQuestMenuPort() {
        return (player, npcId, title) -> { };
    }

    @Bean
    public NpcPresentationPort npcPresentationPort() {
        return new TestNpcPresentationPort();
    }

    @Bean
    public InventoryRewardPort inventoryRewardPort() {
        return new TestInventoryRewardPort();
    }

    @Bean
    public EconomyRewardPort economyRewardPort() {
        return (playerId, amount) ->
                RewardDeliveryResult.success();
    }

    @Bean
    public PassiveEffectPort passiveEffectPort() {
        return (playerId, ability, value) -> CompletableFuture.completedStage(
                PassiveEffectResult.applied());
    }

    @Bean
    public GameplaySourceCatalog questSourceCatalog() {
        return TestGameplaySourceCatalog.vanilla();
    }

    @Bean
    public RewardItemTypeCatalog rewardItemTypeCatalog() {
        return TestRewardItemTypeCatalog.vanilla();
    }

    @Bean
    public CraftableItemCatalog craftableItemCatalog() {
        return item -> true;
    }

    @Bean
    public RewardsFile rewardsFile(Path dataFolderPath) {
        return new RewardsFile(dataFolderPath.resolve("rewards.yml"));
    }

    @Bean
    public AreaFile areaFile(Path dataFolderPath) {
        return new AreaFile(dataFolderPath.resolve("areas.yml"));
    }

    @Bean
    public WorldCatalog worldCatalog() {
        return () -> Set.of("world", "world_nether", "world_the_end");
    }

    @Bean
    public PlayerPositionSource playerPositionSource() {
        return player -> Optional.empty();
    }

    @Bean
    public PlatformTaskScheduler platformTaskScheduler() {
        return new TestPlatformTaskScheduler();
    }

    @Bean
    public CampaignNotificationScheduler campaignNotificationScheduler(
            PlatformTaskScheduler scheduler) {
        return (playerId, delay, ready, unavailable) -> scheduler.scheduleAsync(delay, () -> {
            try {
                if (!scheduler.executeForPlayer(playerId, ready)) {
                    unavailable.run();
                }
            } catch (RuntimeException exception) {
                unavailable.run();
            }
        });
    }

    @Bean
    public GuidanceNotificationOutput guidanceNotificationOutput(
            NotificationCoordinator notificationCoordinator) {
        return (playerId, notification) -> notificationCoordinator.enqueue(playerId, notification);
    }

    @Bean
    public TestEncounterEntitySpawner encounterEntitySpawner() {
        return new TestEncounterEntitySpawner();
    }

    @Bean
    @org.springframework.context.annotation.Primary
    public TestEncounterStartFeedback encounterStartFeedback() {
        return new TestEncounterStartFeedback();
    }

    @Bean
    public PlayerItemGateway playerItemGateway() {
        return new PlayerItemGateway() {
            @Override
            public int count(UUID player, ItemKey item) {
                return 0;
            }

            @Override
            public RemovalResult remove(UUID player, ItemKey item, int amount) {
                return RemovalResult.PLAYER_NOT_AVAILABLE;
            }
        };
    }

    @Bean
    public AbilityConfigLoader abilityConfigLoader() {
        return new AbilityConfigLoader();
    }

    @Bean
    public List<AbilityDefinition> abilityDefinitions(AbilityConfigLoader loader) throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/abilities.yml")) {
            if (input == null) {
                throw new FileNotFoundException("abilities.yml not found!");
            }
            return loader.load(input);
        }
    }

    @Bean
    public List<NpcDefinition> getNpcs(NpcLoader loader) {
            return loader.loadAllNpcs();
    }

    @Bean
    public ExperienceCurve experienceCurve(ExperienceCurveConfigLoader loader) throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/xpcurve.yml")) {
            if (input == null) {
                throw new FileNotFoundException("xpcurve.yml not found!");
            }
            return loader.load(input);
        }
    }

    @Bean
    public DataSource dataSource() {
        SingleConnectionDataSource dataSource = new SingleConnectionDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl("jdbc:sqlite::memory:?foreign_keys=on");
        dataSource.setSuppressClose(true);
        return dataSource;
    }

    @Bean
    public Map<String, Achievement> achievements(AchievementLoader loader) {
        return loader.loadAllAchievements();
    }

    @Bean
    public Logger logger() {
        return Logger.getLogger("Adventara");
    }

    @Bean
    public Flyway flyway(DataSource dataSource) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
        return flyway;
    }

    /** Mirrors plugin startup: quest and encounter definitions precede player data loading. */
    @Bean
    @DependsOn("flyway")
    public SmartInitializingSingleton synchronizeDefinitions(
            QuestDefinitionSynchronizer synchronizer,
            EncounterDefinitionRegistrar encounters
    ) {
        return () -> {
            synchronizer.synchronize();
            encounters.registerDefinitions();
        };
    }

    /** Inline, as before: the stores run their work synchronously in these tests. */
    @Bean
    public DatabaseWorker databaseWorker() {
        return DatabaseWorkers.inline();
    }

    @Bean
    public TaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("quest-scheduler-");
        scheduler.initialize();
        return scheduler;
    }

    @Bean
    public DSLContext dslContext(DataSource dataSource) {
        return DslContexts.create(dataSource);
    }

    @Bean
    public Path dataFolderPath(@Value("${adventara.test.data-folder:src/test/resources}") String dataFolder) {
        return Path.of(dataFolder);
    }

    @Bean
    @Qualifier("questResourceNames")
    public List<String> questResourceNames(Path dataFolderPath) throws IOException {
        return yamlResourceNames(dataFolderPath.resolve("quests"));
    }

    @Bean
    @Qualifier("dialogueResourceNames")
    public List<String> dialogueResourceNames(Path dataFolderPath) throws IOException {
        return yamlResourceNames(dataFolderPath.resolve("dialogues"));
    }

    @Bean
    @Qualifier("encounterResourceNames")
    public List<String> encounterResourceNames(Path dataFolderPath) throws IOException {
        return yamlResourceNames(dataFolderPath.resolve("encounters"));
    }

    @Bean
    @Qualifier("campaignResourceNames")
    public List<String> campaignResourceNames(Path dataFolderPath) throws IOException {
        return yamlResourceNames(dataFolderPath.resolve("campaigns"));
    }

    private List<String> yamlResourceNames(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return List.of();
        }

        try (Stream<Path> stream = Files.list(directory)) {
            return stream.filter(p -> !Files.isDirectory(p))
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".yml") || n.endsWith(".yaml"))
                    .sorted()
                    .toList();
        }
    }

    @Bean
    public EventBus eventBus() {
        return new AppConfig().eventBus();
    }
}
