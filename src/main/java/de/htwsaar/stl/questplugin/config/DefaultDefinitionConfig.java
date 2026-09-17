package de.htwsaar.stl.questplugin.config;

import lombok.RequiredArgsConstructor;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Installs the quest and campaign definitions bundled with the plugin into the
 * data folder. Existing files are preserved so server owners can customize the
 * defaults without having their changes overwritten during an update.
 */
@RequiredArgsConstructor
public class DefaultDefinitionConfig {

    public static final List<String> QUEST_FILES = List.of(
            "A_Lumberjacks_Day.yml",
            "Creatures_at_the_Treeline.yml",
            "Defend_Ashwood.yml",
            "Last_Stand_at_Dawn.yml",
            "Rebuild_the_Arsenal.yml",
            "Scouts_on_the_Road.yml",
            "Storm_the_Raider_Camp.yml",
            "Supplies_for_the_Watch.yml",
            "The_Old_Farmers_Request.yml",
            "Timber_for_the_Barricades.yml"
    );

    public static final List<String> CAMPAIGN_FILES = List.of(
            "ashwood_alarm.yml",
            "broken_banner.yml"
    );

    private final JavaPlugin plugin;

    /** Copies every missing bundled quest definition into {@code quests/}. */
    public void saveDefaultQuests(Path dataFolderPath) {
        saveMissingResources(dataFolderPath, "quests", QUEST_FILES);
    }

    /** Copies every missing bundled campaign definition into {@code campaigns/}. */
    public void saveDefaultCampaigns(Path dataFolderPath) {
        saveMissingResources(dataFolderPath, "campaigns", CAMPAIGN_FILES);
    }

    private void saveMissingResources(
            Path dataFolderPath,
            String directory,
            List<String> fileNames
    ) {
        for (String fileName : fileNames) {
            String resourcePath = directory + "/" + fileName;
            if (Files.notExists(dataFolderPath.resolve(resourcePath))) {
                plugin.saveResource(resourcePath, false);
            }
        }
    }
}
