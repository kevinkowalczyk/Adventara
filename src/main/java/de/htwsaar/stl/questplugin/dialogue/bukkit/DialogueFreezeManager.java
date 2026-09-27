package de.htwsaar.stl.questplugin.dialogue.bukkit;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class DialogueFreezeManager {

    private final Map<UUID, FrozenPlayer> frozenPlayers = new HashMap<>();

    public boolean freeze(Player player) {
        UUID playerId = player.getUniqueId();

        if (frozenPlayers.containsKey(playerId)) {
            return true;
        }

        if (player.isInsideVehicle()) {
            return false;
        }

        Location location = player.getLocation().clone();
        float walkSpeed = player.getWalkSpeed();
        player.setWalkSpeed(0.0f);
        player.setVelocity(new Vector());
        frozenPlayers.put(playerId, new FrozenPlayer(player, location, walkSpeed));
        return true;
    }

    public boolean isFrozen(UUID playerId) {
        return frozenPlayers.containsKey(playerId);
    }

    public Location lockedLocation(UUID playerId) {
        FrozenPlayer frozen = frozenPlayers.get(playerId);
        return frozen == null ? null : frozen.location().clone();
    }

    public void unfreeze(UUID playerId) {
        FrozenPlayer frozen = frozenPlayers.remove(playerId);
        if (frozen != null) {
            frozen.player().setWalkSpeed(frozen.walkSpeed());
        }
    }

    private record FrozenPlayer(Player player, Location location, float walkSpeed) {}
}
