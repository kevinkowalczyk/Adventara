package de.htwsaar.stl.questplugin.minecraft.mapper;

import de.htwsaar.stl.questplugin.minecraft.mapper.records.EntityKillMapping;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
public class BlockMapper {

    private final Map<Material, BlockBreakMapping> template = new EnumMap<>(Material.class);

    public BlockMapper() {

        // ---- Wood (Fallback via Tag.LOGS in resolve()) ----
        template.put(Material.OAK_LOG,        mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 5));
        template.put(Material.SPRUCE_LOG,     mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 7));
        template.put(Material.DARK_OAK_LOG,   mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 8));
        template.put(Material.BIRCH_LOG,      mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 8));
        template.put(Material.ACACIA_LOG,     mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 7));
        template.put(Material.JUNGLE_LOG,     mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 8));
        template.put(Material.CRIMSON_STEM,   mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 10));
        template.put(Material.WARPED_STEM,    mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 10));

        // ---- Leaves ----
        template.put(Material.OAK_LEAVES,     mapping(SkillType.WOODCUTTING, QuestTargetType.LEAVES, 1));
        template.put(Material.SPRUCE_LEAVES,  mapping(SkillType.WOODCUTTING, QuestTargetType.LEAVES, 1));
        template.put(Material.BIRCH_LEAVES,   mapping(SkillType.WOODCUTTING, QuestTargetType.LEAVES, 1));
        template.put(Material.JUNGLE_LEAVES,  mapping(SkillType.WOODCUTTING, QuestTargetType.LEAVES, 1));

        // ---- Stone / Dirt ----
        template.put(Material.STONE,          mapping(SkillType.MINING, QuestTargetType.STONE, 1));
        template.put(Material.COBBLESTONE,    mapping(SkillType.MINING, QuestTargetType.STONE, 1));
        template.put(Material.DEEPSLATE,      mapping(SkillType.MINING, QuestTargetType.STONE, 2));
        template.put(Material.DIRT,           mapping(null,       QuestTargetType.DIRT, 0));
        template.put(Material.GRASS_BLOCK,    mapping(null,       QuestTargetType.DIRT, 0));
        template.put(Material.SAND,           mapping(SkillType.MINING, QuestTargetType.SAND, 1));
        template.put(Material.RED_SAND,       mapping(SkillType.MINING, QuestTargetType.SAND, 1));
        template.put(Material.GRAVEL,         mapping(SkillType.MINING, QuestTargetType.GRAVEL, 1));
        template.put(Material.CLAY,           mapping(SkillType.MINING, QuestTargetType.CLAY, 2));
        template.put(Material.ICE,            mapping(SkillType.MINING, QuestTargetType.ICE, 1));
        template.put(Material.PACKED_ICE,     mapping(SkillType.MINING, QuestTargetType.ICE, 2));
        template.put(Material.OBSIDIAN,       mapping(SkillType.MINING, QuestTargetType.OBSIDIAN, 20));
        template.put(Material.CRYING_OBSIDIAN,mapping(SkillType.MINING, QuestTargetType.OBSIDIAN, 25));

        // ---- Ores ----
        template.put(Material.COAL_ORE,                 mapping(SkillType.MINING, QuestTargetType.COAL, 2));
        template.put(Material.DEEPSLATE_COAL_ORE,       mapping(SkillType.MINING, QuestTargetType.COAL, 3));
        template.put(Material.IRON_ORE,                 mapping(SkillType.MINING, QuestTargetType.IRON, 10));
        template.put(Material.DEEPSLATE_IRON_ORE,       mapping(SkillType.MINING, QuestTargetType.IRON, 12));
        template.put(Material.GOLD_ORE,                 mapping(SkillType.MINING, QuestTargetType.GOLD, 15));
        template.put(Material.DEEPSLATE_GOLD_ORE,       mapping(SkillType.MINING, QuestTargetType.GOLD, 17));
        template.put(Material.NETHER_GOLD_ORE,          mapping(SkillType.MINING, QuestTargetType.GOLD, 10));
        template.put(Material.DIAMOND_ORE,              mapping(SkillType.MINING, QuestTargetType.DIAMOND, 50));
        template.put(Material.DEEPSLATE_DIAMOND_ORE,    mapping(SkillType.MINING, QuestTargetType.DIAMOND, 55));
        template.put(Material.EMERALD_ORE,              mapping(SkillType.MINING, QuestTargetType.EMERALD, 45));
        template.put(Material.DEEPSLATE_EMERALD_ORE,    mapping(SkillType.MINING, QuestTargetType.EMERALD, 50));
        template.put(Material.REDSTONE_ORE,             mapping(SkillType.MINING, QuestTargetType.REDSTONE, 8));
        template.put(Material.DEEPSLATE_REDSTONE_ORE,   mapping(SkillType.MINING, QuestTargetType.REDSTONE, 9));
        template.put(Material.LAPIS_ORE,                mapping(SkillType.MINING, QuestTargetType.LAPIS, 8));
        template.put(Material.DEEPSLATE_LAPIS_ORE,      mapping(SkillType.MINING, QuestTargetType.LAPIS, 9));
        template.put(Material.ANCIENT_DEBRIS,           mapping(SkillType.MINING, QuestTargetType.NETHERITE, 100));

        // ---- Wool (Fallback via Tag.WOOL in resolve()) ----
        template.put(Material.WHITE_WOOL,     mapping(SkillType.FARMING, QuestTargetType.WOOL, 1));

        // ---- Plants ----
        template.put(Material.WHEAT,          mapping(SkillType.FARMING, QuestTargetType.WHEAT, 2));
        template.put(Material.CARROTS,        mapping(SkillType.FARMING, QuestTargetType.CARROT, 2));
        template.put(Material.POTATOES,       mapping(SkillType.FARMING, QuestTargetType.POTATO, 2));
        template.put(Material.BEETROOTS,      mapping(SkillType.FARMING, QuestTargetType.BEETROOT, 2));
        template.put(Material.PUMPKIN,        mapping(SkillType.FARMING, QuestTargetType.PUMPKIN, 3));
        template.put(Material.MELON,          mapping(SkillType.FARMING, QuestTargetType.MELON, 3));
        template.put(Material.SUGAR_CANE,     mapping(SkillType.FARMING, QuestTargetType.SUGAR_CANE, 1));
        template.put(Material.CACTUS,         mapping(SkillType.FARMING, QuestTargetType.CACTUS, 1));
        template.put(Material.NETHER_WART,    mapping(SkillType.FARMING, QuestTargetType.NETHER_WART, 3));
        template.put(Material.RED_MUSHROOM,   mapping(SkillType.FARMING, QuestTargetType.MUSHROOM, 2));
        template.put(Material.BROWN_MUSHROOM, mapping(SkillType.FARMING, QuestTargetType.MUSHROOM, 2));
    }

    private BlockBreakMapping mapping(SkillType skillType, QuestTargetType questTargetType, int xp) {
        Optional<BlockBreakMapping.AbilityGain> gain = skillType == null
                ? Optional.empty()
                : Optional.of(new BlockBreakMapping.AbilityGain(skillType, xp));

        return new BlockBreakMapping(gain, Optional.ofNullable(questTargetType));
    }

    public Map<Material, BlockBreakMapping> getAll() {
        return Collections.unmodifiableMap(template);
    }

    public Optional<BlockBreakMapping> resolve(Material material) {

        if (template.containsKey(material)) {
            return Optional.ofNullable(template.get(material));
        }

        if (Tag.LOGS.isTagged(material)) {
            return Optional.of(
                    mapping(SkillType.WOODCUTTING, QuestTargetType.WOOD, 1)
            );
        }

        if (Tag.WOOL.isTagged(material)) {
            return Optional.of(
                    mapping(SkillType.FARMING, QuestTargetType.WOOL, 1)
            );
        }

        return Optional.empty();
    }
}