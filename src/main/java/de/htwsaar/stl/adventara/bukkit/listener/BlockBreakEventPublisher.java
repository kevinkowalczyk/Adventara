package de.htwsaar.stl.adventara.bukkit.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.quest.bukkit.mapper.BlockMapper;
import de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent;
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