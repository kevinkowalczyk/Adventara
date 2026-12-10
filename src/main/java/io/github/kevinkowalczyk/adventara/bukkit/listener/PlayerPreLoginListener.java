package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent.Result;

/**
 * Loads the player's data while the client waits in the login screen, so the player never enters
 * the world without it.
 *
 * <p>Paper fires this event on a thread that may block. Loading runs at
 * {@link EventPriority#HIGHEST}, after other plugins had their say about bans and whitelists. A
 * login denied after this handler is cleaned up by the join grace period.</p>
 */
@RequiredArgsConstructor
@org.springframework.stereotype.Component
public class PlayerPreLoginListener implements Listener {

    static final Component ALREADY_ONLINE = Component.text("You're already logged in!");
    static final Component LOAD_FAILED = Component.text("Your data could not be loaded. Please try again.");
    static final Component LOAD_TIMED_OUT = Component.text("Loading your data took too long. Please try again.");

    private final PlayerLoginUseCase logins;

    @EventHandler(priority = EventPriority.HIGHEST)
    public void loadPlayerData(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != Result.ALLOWED) {
            return; // banned, not whitelisted or denied by another plugin
        }
        switch (logins.loadBeforeJoin(event.getUniqueId())) {
            case LOADED -> { }
            case ALREADY_ONLINE -> event.disallow(Result.KICK_OTHER, ALREADY_ONLINE);
            case FAILED -> event.disallow(Result.KICK_OTHER, LOAD_FAILED);
            case TIMED_OUT -> event.disallow(Result.KICK_OTHER, LOAD_TIMED_OUT);
        }
    }
}
