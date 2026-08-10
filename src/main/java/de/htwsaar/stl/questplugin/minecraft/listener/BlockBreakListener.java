package de.htwsaar.stl.questplugin.minecraft.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.ability.skills.AbilitySkillService;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.minecraft.mapper.BlockMapper;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import de.htwsaar.stl.questplugin.minecraft.tracker.BlockTrackerService;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BlockBreakListener implements Listener {

    private final AbilitySkillService perkService;
    private final BlockTrackerService trackerService;
    private final BlockMapper mapper;
    private final EventBus eventBus;

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Chunk chunk = event.getBlock().getChunk();
        Block block = event.getBlock();

        if (trackerService.removeBlock(chunk.getX(), chunk.getZ(), block.getX(),  block.getY(), block.getZ())) {
            return;
        }

        Player player = event.getPlayer();

        player.sendMessage("Damage: " + player.getAttribute(Attribute.ATTACK_DAMAGE)
                .getBaseValue()
        );

        mapper.resolve(block.getType()).ifPresent(mapping ->
            handleBlockBreak(player, block, mapping)
        );
    }

    private void handleBlockBreak(Player player, Block block, BlockBreakMapping mapping) {
        Optional<BlockBreakMapping.AbilityGain> abilityGain =
                calculateAbilityGain(player, mapping);

        abilityGain.ifPresent(gain -> handleDoubleDrop(player, block, gain));

        eventBus.post(new BlockBrokenEvent(
                player.getUniqueId(),
                mapping.questTargetType(),
                abilityGain
        ));
    }

    private Optional<BlockBreakMapping.AbilityGain> calculateAbilityGain(Player player, BlockBreakMapping mapping) {
        return mapping.abilityGain()
                .map(gain -> {
                    double multiplier = perkService.getXpMultiplier(
                            player.getUniqueId(),
                            gain.abilityType()
                    );

                    int adjustedXp = (int) Math.round(gain.xp() * multiplier);

                    return new BlockBreakMapping.AbilityGain(
                            gain.abilityType(),
                            adjustedXp
                    );
                });
    }

    private void handleDoubleDrop(Player player, Block block, BlockBreakMapping.AbilityGain gain) {
        if (!perkService.rollDoubleDrop(player.getUniqueId(), gain.abilityType())) {
            return;
        }

        ItemStack tool = player.getInventory().getItemInMainHand();

        Collection<ItemStack> drops = block.getDrops(tool);

        for (ItemStack drop : drops) {
            block.getWorld().dropItemNaturally(
                    block.getLocation(),
                    drop
            );
        }
    }
}