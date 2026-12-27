package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReferenceChecker;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.springframework.stereotype.Component;

/** Runs the unloaded-world check once the server has finished loading all worlds. */
@Component
public class WorldReferenceCheckListener implements Listener {

    private final WorldReferenceChecker checker;

    public WorldReferenceCheckListener(WorldReferenceChecker checker) {
        this.checker = checker;
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        checker.warnAboutUnloadedWorlds();
    }
}
