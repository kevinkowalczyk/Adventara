package de.htwsaar.stl.questplugin;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.achievement.loader.AchievementLoader;
import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.config.AppConfig;
import de.htwsaar.stl.questplugin.config.ExecutorsConfig;
import de.htwsaar.stl.questplugin.config.ScheduledExecutorConfig;
import de.htwsaar.stl.questplugin.delivery.domain.ItemKey;
import de.htwsaar.stl.questplugin.delivery.domain.RemovalResult;
import de.htwsaar.stl.questplugin.delivery.infrastructure.PlayerItemGateway;
import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.loader.NpcLoader;
import de.htwsaar.stl.questplugin.quest.definition.QuestDefinitionSynchronizer;
import de.htwsaar.stl.questplugin.skills.domain.ability.definition.AbilityConfigLoader;
import de.htwsaar.stl.questplugin.skills.domain.ability.definition.AbilityDefinition;
import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurve;
import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurveConfigLoader;
import org.bukkit.plugin.java.JavaPlugin;
import org.flywaydb.core.Flyway;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import javax.sql.DataSource;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.logging.Logger;
import java.util.stream.Stream;

@Configuration
@ComponentScan(
        basePackages = "de.htwsaar.stl.questplugin",
        excludeFilters = {
                @ComponentScan.Filter(
                        type = FilterType.ASSIGNABLE_TYPE,
                        classes = {AppConfig.class, ExecutorsConfig.class, ScheduledExecutorConfig.class}
                ),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "de\\.htwsaar\\.stl\\.questplugin\\.minecraft\\..*"
                ),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = ".*\\.bukkit(\\..*)?"
                )
        }
)
public class TestConfig {

    @Bean
    public MainThreadExecutor mainThreadExecutor() {
        return new TestMainThreadExecutor();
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
    public Map<AchievementType, Achievement> achievements(AchievementLoader loader) {
        return loader.loadAllAchievements();
    }

    @Bean
    public Logger logger() {
        return Logger.getLogger("QuestPlugin");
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

    /** Mirrors plugin startup: quest definitions exist before player data is loaded. */
    @Bean
    @DependsOn("flyway")
    public SmartInitializingSingleton synchronizeQuestDefinitions(
            QuestDefinitionSynchronizer synchronizer
    ) {
        return synchronizer::synchronize;
    }

    @Bean
    @Qualifier("progressExecutor")
    public Executor progressExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("statusExecutor")
    public Executor statusExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("skillExecutor")
    public Executor skillExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("playerDataExecutor")
    public Executor playerDataExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("discoveryExecutor")
    public Executor playerDiscoveryExecutor() {
        return Runnable::run;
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
        return DSL.using(dataSource, SQLDialect.SQLITE);
    }

    @Bean
    public Path dataFolderPath() {
        return Path.of("src/test/resources");
    }

    @Bean
    @Qualifier("questResourceNames")
    public List<String> questResourceNames(Path dataFolderPath) throws IOException {
        return yamlResourceNames(dataFolderPath.resolve("quests"));
    }

    @Bean
    @Qualifier("campaignExecutor")
    public Executor campaignExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("dialogueResourceNames")
    public List<String> dialogueResourceNames(Path dataFolderPath) throws IOException {
        return yamlResourceNames(dataFolderPath.resolve("dialogues"));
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
        return new EventBus();
    }
}
