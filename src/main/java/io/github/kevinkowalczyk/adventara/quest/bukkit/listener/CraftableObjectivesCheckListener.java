package io.github.kevinkowalczyk.adventara.quest.bukkit.listener;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.CraftableObjectivesCheck;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.springframework.stereotype.Component;

/** Runs the uncraftable-item check once the server has finished loading recipes. */
@Component
public class CraftableObjectivesCheckListener implements Listener {

    private final CraftableObjectivesCheck check;

    public CraftableObjectivesCheckListener(CraftableObjectivesCheck check) {
        this.check = check;
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        check.warnAboutUncraftableItems();
    }
}
