package io.github.kevinkowalczyk.adventara.bootstrap.config;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader.RewardsFile;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.event.AdventaraSubscriberIndex;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.plugin.java.JavaPlugin;
import org.greenrobot.eventbus.EventBus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public Path dataFolderPath(JavaPlugin plugin) throws IOException {

        Path dataFolderPath = plugin.getDataFolder().toPath();

        Files.createDirectories(dataFolderPath);

        return dataFolderPath;
    }

    /** Installs the bundled {@code rewards.yml} when the operator has none yet. */
    @Bean
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public RewardsFile rewardsFile(Path dataFolderPath, JavaPlugin plugin) {
        Path rewardsFile = dataFolderPath.resolve(DefaultDefinitionConfig.REWARD_FILE);
        if (!Files.exists(rewardsFile)) {
            plugin.saveResource(DefaultDefinitionConfig.REWARD_FILE, false);
        }
        return new RewardsFile(rewardsFile);
    }

    @Bean
    @Qualifier("questResourceNames")
    public List<String> questResourceNames(
            Path dataFolderPath,
            DefaultDefinitionConfig defaultDefinitionConfig
    ) throws IOException {
        defaultDefinitionConfig.saveDefaultQuests(dataFolderPath);
        return filterBundledDefinitions(
                yamlResourceNames(dataFolderPath.resolve("quests")),
                defaultDefinitionConfig,
                Type.QUEST
        );
    }

    @Bean
    @Qualifier("dialogueResourceNames")
    public List<String> dialogueResourceNames(
            Path dataFolderPath,
            DefaultDefinitionConfig defaultDefinitionConfig
    ) throws IOException {
        defaultDefinitionConfig.saveDefaultDialogues(dataFolderPath);

        return filterBundledDefinitions(
                yamlResourceNames(dataFolderPath.resolve("dialogues")),
                defaultDefinitionConfig,
                Type.DIALOGUE
        );
    }

    @Bean
    @Qualifier("encounterResourceNames")
    public List<String> encounterResourceNames(
            Path dataFolderPath, DefaultDefinitionConfig defaultDefinitionConfig) throws IOException {
        defaultDefinitionConfig.saveDefaultEncounters(dataFolderPath);
        return filterBundledDefinitions(
                yamlResourceNames(dataFolderPath.resolve("encounters")),
                defaultDefinitionConfig,
                Type.ENCOUNTER
        );
    }

    @Bean
    @Qualifier("campaignResourceNames")
    public List<String> campaignResourceNames(
            Path dataFolderPath,
            DefaultDefinitionConfig defaultDefinitionConfig
    ) throws IOException {
        defaultDefinitionConfig.saveDefaultCampaigns(dataFolderPath);
        return filterBundledDefinitions(
                yamlResourceNames(dataFolderPath.resolve("campaigns")),
                defaultDefinitionConfig,
                Type.CAMPAIGN
        );
    }

    @Bean
    public DefaultDefinitionConfig defaultDefinitionConfig(JavaPlugin plugin) {
        return new DefaultDefinitionConfig(plugin);
    }

    private List<String> yamlResourceNames(Path directory) throws IOException {
        Files.createDirectories(directory);

        try (Stream<Path> files = Files.list(directory)) {
            return files
                    .filter(p -> !Files.isDirectory(p))
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".yml") || name.endsWith(".yaml"))
                    .sorted()
                    .toList();
        }
    }

    private List<String> filterBundledDefinitions(
            List<String> resourceNames,
            DefaultDefinitionConfig defaultDefinitionConfig,
            Type type
    ) {
        if (defaultDefinitionConfig.isEnabled()) {
            return resourceNames;
        }

        return resourceNames.stream()
                .filter(name -> switch (type) {
                    case QUEST -> !defaultDefinitionConfig.isBundledQuest(name);
                    case DIALOGUE -> !defaultDefinitionConfig.isBundledDialogue(name);
                    case CAMPAIGN -> !defaultDefinitionConfig.isBundledCampaign(name);
                    case ENCOUNTER -> !defaultDefinitionConfig.isBundledEncounter(name);
                })
                .toList();
    }

    @Bean
    public EventBus eventBus() {
        return EventBus.builder()
                .addIndex(new AdventaraSubscriberIndex())
                .strictMethodVerification(true)
                .throwSubscriberException(false)
                .sendSubscriberExceptionEvent(false)
                .sendNoSubscriberEvent(false)
                .logNoSubscriberMessages(false)
                .build();
    }

    private enum Type {
        QUEST, DIALOGUE, CAMPAIGN, ENCOUNTER
    }

}
