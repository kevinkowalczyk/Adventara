package io.github.kevinkowalczyk.adventara.bootstrap.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.*;

class DefaultDefinitionConfigTest {

    private static final String EXISTING_QUEST_FILE = "A_Lumberjacks_Day.yml";

    @TempDir
    private Path dataFolderPath;

    private JavaPlugin plugin;
    private FileConfiguration fileConfiguration;
    private DefaultDefinitionConfig config;

    @BeforeEach
    void setUp() {
        plugin = mock(JavaPlugin.class);
        fileConfiguration = mock(FileConfiguration.class);
        when(plugin.getConfig()).thenReturn(fileConfiguration);
        when(fileConfiguration.getBoolean("default-content.enabled", true)).thenReturn(true);
        config = new DefaultDefinitionConfig(plugin);
    }

    @Nested
    class SaveDefaultQuests {

        @Test
        void copiesEveryMissingBundledQuest() {
            // Act
            config.saveDefaultQuests(dataFolderPath);

            // Assert
            DefaultDefinitionConfig.QUEST_FILES.forEach(fileName ->
                    verify(plugin).saveResource("quests/" + fileName, false));
        }

        @Test
        void preservesAnExistingDefinition() throws IOException {
            // Arrange
            Path existingQuest = dataFolderPath.resolve("quests").resolve(EXISTING_QUEST_FILE);
            Files.createDirectories(existingQuest.getParent());
            Files.writeString(existingQuest, "customized: true");

            // Act
            config.saveDefaultQuests(dataFolderPath);

            // Assert
            verify(plugin, never()).saveResource("quests/" + EXISTING_QUEST_FILE, false);
        }
    }

    @Nested
    class SaveDefaultCampaigns {

        @Test
        void copiesEveryMissingBundledCampaign() {
            // Act
            config.saveDefaultCampaigns(dataFolderPath);

            // Assert
            DefaultDefinitionConfig.CAMPAIGN_FILES.forEach(fileName ->
                    verify(plugin).saveResource("campaigns/" + fileName, false));
        }
    }

    @Nested
    class WhenDisabled {

        @Test
        void doesNotCopyBundledDefinitions() {
            // Arrange
            when(fileConfiguration.getBoolean("default-content.enabled", true)).thenReturn(false);

            // Act
            config.saveDefaultQuests(dataFolderPath);
            config.saveDefaultCampaigns(dataFolderPath);

            // Assert
            DefaultDefinitionConfig.QUEST_FILES.forEach(fileName ->
                    verify(plugin, never()).saveResource("quests/" + fileName, false));
            DefaultDefinitionConfig.CAMPAIGN_FILES.forEach(fileName ->
                    verify(plugin, never()).saveResource("campaigns/" + fileName, false));
        }
    }
}
