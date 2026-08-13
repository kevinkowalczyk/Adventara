package de.htwsaar.stl.questplugin.minecraft.mapper;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.minecraft.ability.BlockAbilityMapping;
import org.bukkit.Material;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
public class BlockAbilityMapper {

    private final Map<Material, BlockAbilityMapping> mappings = new EnumMap<>(Material.class);

    public BlockAbilityMapper() {
        mappings.put(Material.STONE, new BlockAbilityMapping(AbilityType.MINING, 1));
        mappings.put(Material.COAL_ORE, new BlockAbilityMapping(AbilityType.MINING, 5));
        mappings.put(Material.IRON_ORE, new BlockAbilityMapping(AbilityType.MINING, 10));
        mappings.put(Material.GOLD_ORE, new BlockAbilityMapping(AbilityType.MINING, 15));
        mappings.put(Material.DIAMOND_ORE, new BlockAbilityMapping(AbilityType.MINING, 50));
        mappings.put(Material.ANCIENT_DEBRIS, new BlockAbilityMapping(AbilityType.MINING, 100));

        mappings.put(Material.OAK_LOG, new BlockAbilityMapping(AbilityType.WOODCUTTING, 5));
        mappings.put(Material.SPRUCE_LOG, new BlockAbilityMapping(AbilityType.WOODCUTTING, 7));
        mappings.put(Material.DARK_OAK_LOG, new BlockAbilityMapping(AbilityType.WOODCUTTING, 8));
        mappings.put(Material.BIRCH_LOG, new BlockAbilityMapping(AbilityType.WOODCUTTING, 5));
        mappings.put(Material.ACACIA_LOG, new BlockAbilityMapping(AbilityType.WOODCUTTING, 7));
        mappings.put(Material.JUNGLE_LOG, new BlockAbilityMapping(AbilityType.WOODCUTTING, 6));
    }

    public Optional<BlockAbilityMapping> resolve(Material material) {
        return Optional.ofNullable(mappings.get(material));
    }
}