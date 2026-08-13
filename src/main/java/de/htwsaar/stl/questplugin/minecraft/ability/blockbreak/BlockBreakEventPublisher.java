package de.htwsaar.stl.questplugin.minecraft.ability.blockbreak;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.minecraft.mapper.BlockMapper;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockBreakEventPublisher {

    private final BlockMapper mapper;
    private final EventBus eventBus;

    public void publish(Player player, Block block) {
        mapper.resolve(block.getType()).ifPresent(mapping ->
                eventBus.post(new BlockBrokenEvent(
                        player.getUniqueId(),
                        mapping.questTargetType(),
                        mapping.abilityGain()
                ))
        );
    }
}