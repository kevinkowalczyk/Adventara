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
import java.util.List;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DefaultDefinitionConfigTest {

    private static final String EXISTING_QUEST_FILE = "A_Lumberjacks_Day.yml";
    private static final List<String> SINGLE_FILES =
            List.of("npcs.yml", "rewards.yml", "areas.yml", "achievements.yml");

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
    class SaveDefaultFiles {

        @Test
        void copiesMissingFiles() throws IOException {
            // Act
            saveFiles();

            // Assert
            SINGLE_FILES.forEach(fileName -> verify(plugin).saveResource(fileName, false));
        }

        @Test
        void replacesBlankFilesOnlyIfTheBundledQuestsNeedThem() throws IOException {
            // Arrange
            for (String fileName : SINGLE_FILES) {
                Files.writeString(dataFolderPath.resolve(fileName), " \n");
            }

            // Act
            saveFiles();

            // Assert
            verify(plugin).saveResource("npcs.yml", true);
            verify(plugin).saveResource("rewards.yml", true);
            verify(plugin).saveResource("areas.yml", true);
            verifyNotCopied("achievements.yml");
        }

        @Test
        void preservesFilesWithAnyText() throws IOException {
            // Arrange
            for (String fileName : SINGLE_FILES) {
                Files.writeString(dataFolderPath.resolve(fileName), "# my notes");
            }

            // Act
            saveFiles();

            // Assert
            SINGLE_FILES.forEach(this::verifyNotCopied);
        }

        private void verifyNotCopied(String fileName) {
            verify(plugin, never()).saveResource(eq(fileName), anyBoolean());
        }
    }

    private void saveFiles() throws IOException {
        config.saveDefaultNpcs(dataFolderPath);
        config.saveDefaultRewards(dataFolderPath);
        config.saveDefaultAreas(dataFolderPath);
        config.saveDefaultAchievements(dataFolderPath);
    }

    @Nested
    class WhenDisabled {

        @Test
        void doesNotCopyBundledDefinitions() throws IOException {
            // Arrange
            when(fileConfiguration.getBoolean("default-content.enabled", true)).thenReturn(false);

            // Act
            config.saveDefaultQuests(dataFolderPath);
            config.saveDefaultCampaigns(dataFolderPath);
            config.saveDefaultDialogues(dataFolderPath);
            config.saveDefaultEncounters(dataFolderPath);
            saveFiles();

            // Assert
            verify(plugin, never()).saveResource(anyString(), anyBoolean());
        }
    }
}
