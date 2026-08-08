package de.htwsaar.stl.questplugin.minecraft.ability;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class MiningXpListener implements Listener {

    private final AbilityService abilityService;

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Material type = event.getBlock().getType();

        int xp = switch (type) {
            case STONE -> 1;
            case COAL_ORE -> 20;
            case IRON_ORE -> 40;
            case GOLD_ORE -> 100;
            default -> 0;
        };

        if (xp <= 0) {
            return;
        }

        abilityService.addExperience(
                event.getPlayer().getUniqueId(),
                xp,
                AbilityType.MINING,
                XpSource.BLOCK_BREAK
        );
    }
}