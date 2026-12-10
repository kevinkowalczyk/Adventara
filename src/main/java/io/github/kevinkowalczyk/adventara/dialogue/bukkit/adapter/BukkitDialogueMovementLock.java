package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.LockResult;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueMovementLock;
import jakarta.annotation.PreDestroy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class BukkitDialogueMovementLock implements DialogueMovementLock {

    private static final int MAX_DIALOGUE_FOOD_LEVEL = 5;
    private static final int SLOWNESS_DURATION_TICKS = 20 * 60;
    private static final int SLOWNESS_AMPLIFIER = 6;

    private final Map<UUID, FrozenPlayer> frozenPlayers = new ConcurrentHashMap<>();
    private final SlownessController slowness;

    @Autowired
    public BukkitDialogueMovementLock() {
        this(new BukkitSlownessController());
    }

    BukkitDialogueMovementLock(SlownessController slowness) {
        this.slowness = slowness;
    }

    @Override
    public LockResult lock(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        return player == null ? LockResult.PLAYER_UNAVAILABLE : lock(player);
    }

    LockResult lock(Player player) {
        UUID playerId = player.getUniqueId();

        if (frozenPlayers.containsKey(playerId)) {
            return LockResult.LOCKED;
        }

        if (player.isInsideVehicle()) {
            return LockResult.REFUSED;
        }

        int foodLevel = player.getFoodLevel();
        PotionEffect previousSlowness = slowness.apply(player);
        player.setVelocity(new Vector());

        if (foodLevel > MAX_DIALOGUE_FOOD_LEVEL) {
            player.setFoodLevel(MAX_DIALOGUE_FOOD_LEVEL);
        }

        frozenPlayers.put(playerId, new FrozenPlayer(player, foodLevel, previousSlowness));
        return LockResult.LOCKED;
    }

    @Override
    public boolean isLocked(UUID playerId) {
        return frozenPlayers.containsKey(playerId);
    }

    @Override
    public void unlock(UUID playerId) {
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
            unlock(playerId);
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
