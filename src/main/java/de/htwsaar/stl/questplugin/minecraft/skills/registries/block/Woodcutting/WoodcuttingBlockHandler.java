package de.htwsaar.stl.questplugin.minecraft.skills.registries.block.Woodcutting;

import de.htwsaar.stl.questplugin.skills.domain.ability.ActiveEffectService;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityService;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.block.BlockBreakHandler;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import lombok.RequiredArgsConstructor;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WoodcuttingBlockHandler implements BlockBreakHandler {

    private final TreeFellingService treeFellingService;
    private final AbilityService abilityService;
    private final SkillProgressionService skillProgressionService;
    private final ActiveEffectService activeEffectService;

    @Override
    public boolean supports(BlockBreakMapping mapping) {
        return mapping.abilityGain()
                .map(gain -> gain.skillType() == SkillType.WOODCUTTING)
                .orElse(false);
    }

    @Override
    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        int playerLevel = skillProgressionService.getLevel(player.getUniqueId(), SkillType.WOODCUTTING);

        if (abilityService.rollDoubleDrop(SkillType.WOODCUTTING, playerLevel)) {
            increaseDrops(player, block);
        }

        if (activeEffectService.isActive(player.getUniqueId(), AbilityType.TREE_FELLER)
                && abilityService.fellWholeTree(SkillType.WOODCUTTING, playerLevel)) {
            chopWholeTree(player, block);
        }
    }

    private void increaseDrops(Player player, Block block) {
        ItemStack tool = player.getInventory().getItemInMainHand();

        block.getDrops(tool).forEach(item ->
                block.getWorld().dropItemNaturally(block.getLocation(), item)
        );
    }

    private void chopWholeTree(Player player, Block block) {
        ItemStack axe = player.getInventory().getItemInMainHand();

        if (!Tag.ITEMS_AXES.isTagged(axe.getType())) {
            return;
        }

        treeFellingService.fellTree(player, block);
    }
}