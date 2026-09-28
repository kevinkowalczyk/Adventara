package de.htwsaar.stl.adventara.blocktracker.bukkit;

import de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence.WorldRepository;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WorldManager {

    private final WorldRepository worldRepository;
    private final BlockTrackerService blockTrackerService;

    public void initialize() {
        for (World world : Bukkit.getWorlds()) {
            register(world);
        }
    }

    public void register(World world) {
        UUID uuid = world.getUID();

        int worldId = worldRepository.getOrCreate(uuid);

        blockTrackerService.registerWorld(uuid, worldId);
    }
}