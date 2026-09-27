package de.htwsaar.stl.questplugin.dialogue.bukkit;

import jakarta.annotation.PreDestroy;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class DialogueFreezeManager {

    private static final int MAX_DIALOGUE_FOOD_LEVEL = 5;
    private static final int SLOWNESS_DURATION_TICKS = 20 * 60;
    private static final int SLOWNESS_AMPLIFIER = 6;

    private final Map<UUID, FrozenPlayer> frozenPlayers = new HashMap<>();
    private final SlownessController slowness;

    @Autowired
    public DialogueFreezeManager() {
        this(new BukkitSlownessController());
    }

    DialogueFreezeManager(SlownessController slowness) {
        this.slowness = slowness;
    }

    public boolean freeze(Player player) {
        UUID playerId = player.getUniqueId();

        if (frozenPlayers.containsKey(playerId)) {
            return true;
        }

        if (player.isInsideVehicle()) {
            return false;
        }

        int foodLevel = player.getFoodLevel();
        PotionEffect previousSlowness = slowness.apply(player);
        player.setVelocity(new Vector());

        if (foodLevel > MAX_DIALOGUE_FOOD_LEVEL) {
            player.setFoodLevel(MAX_DIALOGUE_FOOD_LEVEL);
        }

        frozenPlayers.put(playerId, new FrozenPlayer(player, foodLevel, previousSlowness));
        return true;
    }

    public boolean isFrozen(UUID playerId) {
        return frozenPlayers.containsKey(playerId);
    }

    public void unfreeze(UUID playerId) {
        FrozenPlayer frozen = frozenPlayers.remove(playerId);
        if (frozen != null) {
            slowness.restore(frozen.player(), frozen.previousSlowness());
            if (frozen.foodLevel() > MAX_DIALOGUE_FOOD_LEVEL) {
                frozen.player().setFoodLevel(frozen.foodLevel());
            }
        }
    }

    @PreDestroy
    void releaseAll() {
        for (UUID playerId : java.util.List.copyOf(frozenPlayers.keySet())) {
            unfreeze(playerId);
        }
    }

    private record FrozenPlayer(Player player, int foodLevel, PotionEffect previousSlowness) {}

    interface SlownessController {
        PotionEffect apply(Player player);
        void restore(Player player, PotionEffect previous);
    }

    private static final class BukkitSlownessController implements SlownessController {
        @Override
        public PotionEffect apply(Player player) {
            PotionEffectType type = PotionEffectType.SLOWNESS;
            PotionEffect previous = player.getPotionEffect(type);
            player.removePotionEffect(type);
            player.addPotionEffect(new PotionEffect(type, SLOWNESS_DURATION_TICKS,
                    SLOWNESS_AMPLIFIER, true, false, false));
            return previous;
        }

        @Override
        public void restore(Player player, PotionEffect previous) {
            PotionEffectType type = PotionEffectType.SLOWNESS;
            player.removePotionEffect(type);
            if (previous != null) {
                player.addPotionEffect(previous);
            }
        }
    }
}
