package io.github.kevinkowalczyk.adventara.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.WorldCatalog;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.springframework.stereotype.Component;

/** Reads exact world names from Bukkit's loaded worlds. */
@Component
public class BukkitWorldCatalog implements WorldCatalog {

    @Override
    public Set<String> loadedWorldNames() {
        return Bukkit.getWorlds().stream()
                .map(World::getName)
                .collect(Collectors.toUnmodifiableSet());
    }
}
