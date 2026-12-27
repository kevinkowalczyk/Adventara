package io.github.kevinkowalczyk.adventara.quest.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.PlayerPositionSource;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Reads an online player's current horizontal position from Bukkit. */
@Component
public class BukkitPlayerPositionSource implements PlayerPositionSource {

    @Override
    public Optional<WorldPosition> currentPosition(UUID player) {
        Player online = player == null ? null : Bukkit.getPlayer(player);
        if (online == null) {
            return Optional.empty();
        }
        Location location = online.getLocation();
        if (location.getWorld() == null
                || !Double.isFinite(location.getX())
                || !Double.isFinite(location.getZ())) {
            return Optional.empty();
        }
        return Optional.of(new WorldPosition(location.getWorld().getName(), location.getX(), location.getZ()));
    }
}
