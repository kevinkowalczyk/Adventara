package io.github.kevinkowalczyk.adventara.bootstrap.config;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AppConfigTest {

    private static final String BUNDLED_QUEST = "A_Lumberjacks_Day.yml";
    private static final String CUSTOM_QUEST = "custom_adventure.yml";
    private static final String BUNDLED_CAMPAIGN = "ashwood_alarm.yml";
    private static final String CUSTOM_CAMPAIGN = "custom_story.yml";
    private static final String BUNDLED_DIALOGUE = "miner_intro.yml";
    private static final String CUSTOM_DIALOGUE = "custom_dialogue.yml";

    @TempDir
    private Path dataFolderPath;

    private final AppConfig appConfig = new AppConfig();

    @Nested
    class EncounterResourceNames {

        @Test
        void discoversYamlFilesInSortedOrder() throws IOException {
            // Arrange
            createDefinition("encounters", "second.yaml");
            createDefinition("encounters", "first.yml");
            createDefinition("encounters", "notes.txt");

            // Act
            var names = appConfig.encounterResourceNames(dataFolderPath, disabledDefaultDefinitions());

            // Assert
            assertThat(names).containsExactly("first.yml", "second.yaml");
        }

        @Test
        void createsAnEmptyDirectoryForFreshServers() throws IOException {
            // Act
            var names = appConfig.encounterResourceNames(dataFolderPath, disabledDefaultDefinitions());

            // Assert
            assertThat(names).isEmpty();
            assertThat(dataFolderPath.resolve("encounters")).isDirectory();
        }
    }

    @Nested
    class QuestResourceNames {

        @Test
        void loadsOnlyCustomQuestsWhenDefaultContentIsDisabled() throws IOException {
            // Arrange
            DefaultDefinitionConfig definitions = disabledDefaultDefinitions();
            createDefinition("quests", BUNDLED_QUEST);
            createDefinition("quests", CUSTOM_QUEST);

            // Act
            List<String> resourceNames = appConfig.questResourceNames(dataFolderPath, definitions);

            // Assert
            assertThat(resourceNames)
                    .as("disabled bundled content should not hide custom quest definitions")
                    .containsExactly(CUSTOM_QUEST);
            verify(definitions).saveDefaultQuests(dataFolderPath);
        }

        @Test
        void includesBundledQuestsWhenDefaultContentIsEnabled() throws IOException {
            // Arrange
            DefaultDefinitionConfig definitions = mock(DefaultDefinitionConfig.class);
            when(definitions.isEnabled()).thenReturn(true);
            createDefinition("quests", BUNDLED_QUEST);
            createDefinition("quests", CUSTOM_QUEST);

            // Act
            List<String> resourceNames = appConfig.questResourceNames(dataFolderPath, definitions);

            // Assert
            assertThat(resourceNames)
                    .as("the default setting should preserve bundled and custom definitions")
                    .containsExactly(BUNDLED_QUEST, CUSTOM_QUEST);
        }
    }

    @Nested
    class DialogueResourceNames {

        @Test
        void loadsOnlyCustomDialoguesWhenDefaultContentIsDisabled() throws IOException {
            // Arrange
            DefaultDefinitionConfig definitions = disabledDefaultDefinitions();
            createDefinition("dialogues", BUNDLED_DIALOGUE);
            createDefinition("dialogues", CUSTOM_DIALOGUE);

            // Act
            List<String> resourceNames = appConfig.dialogueResourceNames(dataFolderPath, definitions);

            // Assert
            assertThat(resourceNames)
                    .as("disabled bundled content should not hide custom dialogue definitions")
                    .containsExactly(CUSTOM_DIALOGUE);
            verify(definitions).saveDefaultDialogues(dataFolderPath);
        }
    }

    @Nested
    class CampaignResourceNames {

        @Test
        void loadsOnlyCustomCampaignsWhenDefaultContentIsDisabled() throws IOException {
            // Arrange
            DefaultDefinitionConfig definitions = disabledDefaultDefinitions();
            createDefinition("campaigns", BUNDLED_CAMPAIGN);
            createDefinition("campaigns", CUSTOM_CAMPAIGN);

            // Act
            List<String> resourceNames = appConfig.campaignResourceNames(dataFolderPath, definitions);

            // Assert
            assertThat(resourceNames)
                    .as("disabled bundled content should not hide custom campaign definitions")
                    .containsExactly(CUSTOM_CAMPAIGN);
            verify(definitions).saveDefaultCampaigns(dataFolderPath);
        }
    }

    private DefaultDefinitionConfig disabledDefaultDefinitions() {
        DefaultDefinitionConfig definitions = mock(DefaultDefinitionConfig.class);
        when(definitions.isEnabled()).thenReturn(false);
        when(definitions.isBundledQuest(BUNDLED_QUEST)).thenReturn(true);
        when(definitions.isBundledCampaign(BUNDLED_CAMPAIGN)).thenReturn(true);
        when(definitions.isBundledDialogue(BUNDLED_DIALOGUE)).thenReturn(true);
        return definitions;
    }

    private void createDefinition(String directory, String fileName) throws IOException {
        Path definitionDirectory = Files.createDirectories(dataFolderPath.resolve(directory));
        Files.writeString(definitionDirectory.resolve(fileName), "id: test");
    }
}
