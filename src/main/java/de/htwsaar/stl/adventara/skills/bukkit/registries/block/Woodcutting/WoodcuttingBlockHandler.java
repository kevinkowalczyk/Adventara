package de.htwsaar.stl.adventara.skills.bukkit.registries.block.Woodcutting;

import de.htwsaar.stl.adventara.skills.bukkit.registries.block.BlockBreakHandler;
import de.htwsaar.stl.adventara.skills.domain.ability.AbilityService;
import de.htwsaar.stl.adventara.skills.domain.ability.ActiveEffectService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillExperienceReward;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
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
    public boolean supports(SkillExperienceReward reward) {
        return reward.skillType() == SkillType.WOODCUTTING;
    }

    @Override
    public void handle(Player player, Block block, SkillExperienceReward reward) {
        int playerLevel = skillProgressionService.getLevel(player.getUniqueId(), SkillType.WOODCUTTING);

        if (abilityService.rollChance(SkillType.WOODCUTTING, AbilityType.DOUBLE_DROP_CHANCE, playerLevel)) {
            increaseDrops(player, block);
        }

        if (activeEffectService.isActive(player.getUniqueId(), AbilityType.TREE_FELLER)) {
            chopWholeTree(player, block);
        }
    }

    /** Adds the extra drops granted by the successful double-drop roll. */
    private void increaseDrops(Player player, Block block) {
        ItemStack tool = player.getInventory().getItemInMainHand();

        block.getDrops(tool).forEach(item ->
                block.getWorld().dropItemNaturally(block.getLocation(), item)
        );
    }

    /** Applies Tree Feller only when the player is holding an axe. */
    private void chopWholeTree(Player player, Block block) {
        ItemStack axe = player.getInventory().getItemInMainHand();

        if (!Tag.ITEMS_AXES.isTagged(axe.getType())) {
            return;
        }

        treeFellingService.fellTree(player, block);
    }
}
