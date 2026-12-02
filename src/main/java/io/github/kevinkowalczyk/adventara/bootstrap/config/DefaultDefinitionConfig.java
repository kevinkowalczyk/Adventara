package io.github.kevinkowalczyk.adventara.bootstrap.config;

import lombok.RequiredArgsConstructor;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Installs bundled quest, campaign, dialogue and encounter definitions into the
 * data folder. Existing files are preserved so server owners can customize the
 * defaults without having their changes overwritten during an update.
 */
@RequiredArgsConstructor
public class DefaultDefinitionConfig {

    private static final String DEFAULT_CONTENT_ENABLED_PATH = "default-content.enabled";

    public static final String NPC_FILE = "npcs.yml";

    /** Item rewards referenced by quests; like the NPCs it is always installed when missing. */
    public static final String REWARD_FILE = "rewards.yml";

    public static final List<String> QUEST_FILES = List.of(
            "A_Lumberjacks_Day.yml",
            "Creatures_at_the_Treeline.yml",
            "Defend_Ashwood.yml",
            "Last_Stand_at_Dawn.yml",
            "Rebuild_the_Arsenal.yml",
            "Routes_for_the_Watch.yml",
            "Scouts_on_the_Road.yml",
            "Storm_the_Raider_Camp.yml",
            "Supplies_for_the_Watch.yml",
            "The_Old_Farmers_Request.yml",
            "The_Miners_Spare_Tools.yml",
            "Timber_for_the_Barricades.yml",
            "miners_materials.yml",
            "p2_firewood_for_elin.yml",
            "p3_shapes_beyond_the_fields.yml",
            "c1_stones_for_the_wall.yml",
            "c2_fuel_for_the_forge.yml",
            "c2_banner_scouts.yml",
            "c4_whispers_in_the_archive.yml",
            "c4_deep_ore.yml",
            "c4_the_ancient_city.yml",
            "c4_morwens_end.yml"
    );

    public static final List<String> CAMPAIGN_FILES = List.of(
            "ashwood_alarm.yml",
            "broken_banner.yml",
            "prologue_arrival.yml",
            "roads_beyond.yml",
            "hollow_below.yml"
    );

    public static final List<String> DIALOGUE_FILES = List.of(
            "farmer_help.yml",
            "miner_intro.yml",
            "miner_spare_tools.yml",
            "miner_supplies_for_the_watch.yml",
            "elin_welcome.yml",
            "elin_everyday.yml",
            "elin_after.yml",
            "rowan_borderwatch.yml",
            "rowan_banner_scouts.yml",
            "rowan_last_stand.yml",
            "rowan_morwen.yml",
            "rowan_after.yml",
            "bram_arsenal.yml",
            "bram_deep.yml",
            "bram_after.yml",
            "mira_sawmill.yml",
            "odo_archive.yml",
            "odo_after.yml",
            "odo_everyday.yml"
    );

    public static final List<String> ENCOUNTER_FILES = List.of(
            "farmer_rescue.yml",
            "banner_scouts.yml",
            "last_stand.yml",
            "raider_camp.yml",
            "morwens_end.yml"
    );

    private final JavaPlugin plugin;

    /**
     * Returns whether definitions shipped inside the plugin should be installed
     * and included in the active definition catalogue.
     */
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean(DEFAULT_CONTENT_ENABLED_PATH, true);
    }

    /** Returns whether the given quest file belongs to the bundled catalogue. */
    public boolean isBundledQuest(String fileName) {
        return QUEST_FILES.contains(fileName);
    }

    /** Returns whether the given campaign file belongs to the bundled catalogue. */
    public boolean isBundledCampaign(String fileName) {
        return CAMPAIGN_FILES.contains(fileName);
    }

    public boolean isBundledDialogue(String fileName) {
        return DIALOGUE_FILES.contains(fileName);
    }

    public boolean isBundledEncounter(String fileName) {
        return ENCOUNTER_FILES.contains(fileName);
    }

    /** Copies missing bundled encounter definitions into {@code encounters/}. */
    public void saveDefaultEncounters(Path dataFolderPath) {
        if (!isEnabled()) {
            return;
        }
        saveMissingResources(dataFolderPath, "encounters", ENCOUNTER_FILES);
    }

    /** Copies every missing bundled quest definition into {@code quests/}. */
    public void saveDefaultQuests(Path dataFolderPath) {
        if (!isEnabled()) {
            return;
        }
        saveMissingResources(dataFolderPath, "quests", QUEST_FILES);
    }

    /** Copies every missing bundled campaign definition into {@code campaigns/}. */
    public void saveDefaultCampaigns(Path dataFolderPath) {
        if (!isEnabled()) {
            return;
        }
        saveMissingResources(dataFolderPath, "campaigns", CAMPAIGN_FILES);
    }

    public void saveDefaultDialogues(Path dataFolderPath) {
        if (!isEnabled()) {
            return;
        }
        saveMissingResources(dataFolderPath, "dialogues", DIALOGUE_FILES);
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
