package de.htwsaar.stl.questplugin.minecraft.mapper;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
public class BlockMapper {

    private final Map<Material, BlockBreakMapping> template = new EnumMap<>(Material.class);

    public BlockMapper() {
        template.put(Material.OAK_LOG,      mapping(AbilityType.WOODCUTTING, QuestTargetType.WOOD, 5));
        template.put(Material.SPRUCE_LOG,   mapping(AbilityType.WOODCUTTING, QuestTargetType.WOOD, 7));
        template.put(Material.DARK_OAK_LOG, mapping(AbilityType.WOODCUTTING, QuestTargetType.WOOD, 8));
        template.put(Material.BIRCH_LOG,    mapping(AbilityType.WOODCUTTING, QuestTargetType.WOOD, 8));
        template.put(Material.ACACIA_LOG,   mapping(AbilityType.WOODCUTTING, QuestTargetType.WOOD, 7));
        template.put(Material.JUNGLE_LOG,   mapping(AbilityType.WOODCUTTING, QuestTargetType.WOOD, 8));

        template.put(Material.STONE,            mapping(AbilityType.MINING, QuestTargetType.STONE, 1));
        template.put(Material.COAL_ORE,         mapping(AbilityType.MINING, QuestTargetType.STONE, 1));
        template.put(Material.IRON_ORE,         mapping(AbilityType.MINING, QuestTargetType.STONE, 10));
        template.put(Material.GOLD_ORE,         mapping(AbilityType.MINING, QuestTargetType.STONE, 15));
        template.put(Material.DIAMOND_ORE,      mapping(AbilityType.MINING, QuestTargetType.STONE, 50));
        template.put(Material.ANCIENT_DEBRIS,   mapping(AbilityType.MINING, QuestTargetType.STONE, 100));
    }

    private BlockBreakMapping mapping(AbilityType ability, QuestTargetType questTargetType, int xp) {
        return new BlockBreakMapping(
                Optional.of(new BlockBreakMapping.AbilityGain(ability, xp)),
                Optional.ofNullable(questTargetType)
        );
    }

    public Optional<BlockBreakMapping> resolve(Material material) {

        if (template.containsKey(material)) {
            return Optional.ofNullable(template.get(material));
        }

        if (Tag.LOGS.isTagged(material)) {
            return Optional.of(
                    mapping(AbilityType.WOODCUTTING, QuestTargetType.WOOD, 1)
            );
        }

        return Optional.empty();
    }
}
