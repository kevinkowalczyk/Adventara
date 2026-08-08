package de.htwsaar.stl.questplugin.minecraft.ability;

import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import de.htwsaar.stl.questplugin.minecraft.mapper.BlockAbilityMapper;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockBreakXpListener implements Listener {

    private final AbilityService abilityService;
    private final BlockAbilityMapper mapper;

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        mapper.resolve(event.getBlock().getType()).ifPresent(mapping -> {
            abilityService.addExperience(
                    event.getPlayer().getUniqueId(),
                    mapping.xp(),
                    mapping.type(),
                    XpSource.BLOCK_BREAK
            );
        });
    }
}