package io.github.kevinkowalczyk.adventara.bootstrap.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Installs the bundled definitions into the data folder while the default content
 * is enabled. Existing files are preserved so server owners can customize the
 * defaults without having their changes overwritten during an update. With the
 * default content disabled nothing is installed.
 */
@Slf4j
@RequiredArgsConstructor
public class DefaultDefinitionConfig {

    private static final String DEFAULT_CONTENT_ENABLED_PATH = "default-content.enabled";

    public static final String NPC_FILE = "npcs.yml";

    /** Item rewards referenced by quests. */
    public static final String REWARD_FILE = "rewards.yml";

    /** Areas referenced by quests and encounters. */
    public static final String AREA_FILE = "areas.yml";

    public static final String ACHIEVEMENT_FILE = "achievements.yml";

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

    /** Installs the bundled NPCs, which the bundled quests refer to. */
    public void saveDefaultNpcs(Path dataFolderPath) throws IOException {
        saveMissingOrBlankFile(dataFolderPath, NPC_FILE);
    }

    /** Installs the bundled reward items, which the bundled quests refer to. */
    public void saveDefaultRewards(Path dataFolderPath) throws IOException {
        saveMissingOrBlankFile(dataFolderPath, REWARD_FILE);
    }

    /** Installs the bundled areas, which the bundled quests and encounters refer to. */
    public void saveDefaultAreas(Path dataFolderPath) throws IOException {
        saveMissingOrBlankFile(dataFolderPath, AREA_FILE);
    }

    /** Installs the bundled achievements; nothing refers to them, so an empty file stays as it is. */
    public void saveDefaultAchievements(Path dataFolderPath) {
        if (isEnabled() && Files.notExists(dataFolderPath.resolve(ACHIEVEMENT_FILE))) {
            plugin.saveResource(ACHIEVEMENT_FILE, false);
        }
    }

    /**
     * Returns whether a file was installed by this plugin version, never edited, and is unwanted now because
     * the default content is disabled. Its references to other bundled definitions would stop the start.
     * An edited file belongs to the server owner and is always used.
     */
    public boolean ignoresBundledFile(Path dataFolderPath, String fileName) throws IOException {
        Path file = dataFolderPath.resolve(fileName);
        if (isEnabled() || !Files.isRegularFile(file)) {
            return false;
        }
        try (InputStream bundled = plugin.getResource(fileName)) {
            if (bundled == null || !Arrays.equals(bundled.readAllBytes(), Files.readAllBytes(file))) {
                return false;
            }
        }
        log.info("Ignoring {}: it is the unchanged bundled file and {} is false",
                fileName, DEFAULT_CONTENT_ENABLED_PATH);
        return true;
    }

    /**
     * The bundled content cannot start without the file, so a blank one counts as missing. A file with any
     * text, even if it is only a comment, belongs to the server owner and is never replaced.
     */
    private void saveMissingOrBlankFile(Path dataFolderPath, String fileName) throws IOException {
        if (!isEnabled()) {
            return;
        }
        Path file = dataFolderPath.resolve(fileName);
        if (Files.notExists(file)) {
            plugin.saveResource(fileName, false);
        } else if (Files.readString(file).isBlank()) {
            plugin.saveResource(fileName, true);
        }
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
