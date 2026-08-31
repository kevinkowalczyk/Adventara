package de.htwsaar.stl.questplugin.minecraft.tracker.block;

import de.htwsaar.stl.questplugin.minecraft.tracker.block.database.WorldRepository;
import jakarta.annotation.PostConstruct;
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

    @PostConstruct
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