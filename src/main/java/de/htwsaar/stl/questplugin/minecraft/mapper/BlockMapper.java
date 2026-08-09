package de.htwsaar.stl.questplugin.minecraft.mapper;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.MappingResultRecord;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BlockMapper {

    private final Map<Material, MappingResultRecord> template = new EnumMap<>(Material.class);

    @PostConstruct
    public void init() {
        template.put(Material.OAK_LOG, new MappingResultRecord(QuestTargetType.WOOD, AbilityType.WOODCUTTING, 5));
        template.put(Material.SPRUCE_LOG, new MappingResultRecord(QuestTargetType.WOOD, AbilityType.WOODCUTTING, 7));
        template.put(Material.DARK_OAK_LOG, new MappingResultRecord(QuestTargetType.WOOD, AbilityType.WOODCUTTING, 8));
        template.put(Material.BIRCH_LOG, new MappingResultRecord(QuestTargetType.WOOD, AbilityType.WOODCUTTING, 8));
        template.put(Material.ACACIA_LOG, new MappingResultRecord(QuestTargetType.WOOD, AbilityType.WOODCUTTING, 7));
        template.put(Material.JUNGLE_LOG, new MappingResultRecord(QuestTargetType.WOOD, AbilityType.WOODCUTTING, 8));
        template.put(Material.STONE, new MappingResultRecord(QuestTargetType.STONE, AbilityType.MINING, 2));
    }

    public Optional<MappingResultRecord> resolve(Material material) {
        return Optional.ofNullable(template.get(material));
    }
}
