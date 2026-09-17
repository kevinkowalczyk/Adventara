package de.htwsaar.stl.questplugin.config;

import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class DefaultDefinitionConfigTest {

    private static final String EXISTING_QUEST_FILE = "A_Lumberjacks_Day.yml";

    @TempDir
    private Path dataFolderPath;

    private JavaPlugin plugin;
    private DefaultDefinitionConfig config;

    @BeforeEach
    void setUp() {
        plugin = mock(JavaPlugin.class);
        config = new DefaultDefinitionConfig(plugin);
    }

    @Test
    void saveDefaultQuests_ShouldCopyEveryMissingBundledQuest() {
        // Act
        config.saveDefaultQuests(dataFolderPath);

        // Assert
        DefaultDefinitionConfig.QUEST_FILES.forEach(fileName ->
                verify(plugin).saveResource("quests/" + fileName, false));
    }

    @Test
    void saveDefaultCampaigns_ShouldCopyEveryMissingBundledCampaign() {
        // Act
        config.saveDefaultCampaigns(dataFolderPath);

        // Assert
        DefaultDefinitionConfig.CAMPAIGN_FILES.forEach(fileName ->
                verify(plugin).saveResource("campaigns/" + fileName, false));
    }

    @Test
    void saveDefaultQuests_ShouldPreserveExistingDefinition() throws IOException {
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
