package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.PreparedLogin;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.domain.exception.AlreadyOnlineException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent.Result;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Loads the player's data while the client waits in the login screen, so the player never enters
 * the world without it.
 *
 * <p>Paper fires this event on a separate thread that may block. Loading runs at
 * {@link EventPriority#HIGHEST}, after other plugins had their say about bans and whitelists. The
 * {@link EventPriority#MONITOR} handler sees the final result and gives up the loaded data if a
 * later listener still denied the login.</p>
 */
@Slf4j
@org.springframework.stereotype.Component
public class PlayerPreLoginListener implements Listener {

    /** Stays well below the client's and proxies' login timeout of about 30 seconds. */
    static final Duration LOAD_TIMEOUT = Duration.ofSeconds(10);

    static final Component ALREADY_ONLINE = Component.text("You're already logged in!");
    static final Component LOAD_FAILED = Component.text("Your data could not be loaded. Please try again.");
    static final Component LOAD_TIMED_OUT = Component.text("Loading your data took too long. Please try again.");

    private final PlayerLoginUseCase logins;
    private final Duration loadTimeout;

    /** Logins loaded by {@link #loadPlayerData} that {@link #releaseDeniedLogin} has not seen yet. */
    private final Map<AsyncPlayerPreLoginEvent, PreparedLogin> loadedLogins = new ConcurrentHashMap<>();

    @Autowired
    public PlayerPreLoginListener(PlayerLoginUseCase logins) {
        this(logins, LOAD_TIMEOUT);
    }

    /** Lets tests use a short timeout. */
    PlayerPreLoginListener(PlayerLoginUseCase logins, Duration loadTimeout) {
        this.logins = logins;
        this.loadTimeout = loadTimeout;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void loadPlayerData(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != Result.ALLOWED) {
            return; // banned, not whitelisted or denied by another plugin
        }
        PreparedLogin login;
        try {
            login = logins.begin(event.getUniqueId());
        } catch (AlreadyOnlineException e) {
            event.disallow(Result.KICK_OTHER, ALREADY_ONLINE);
            return;
        }
        try {
            logins.prepareLogin(login).get(loadTimeout.toMillis(), TimeUnit.MILLISECONDS);
            loadedLogins.put(event, login);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            deny(event, login, LOAD_FAILED);
        } catch (ExecutionException | CancellationException e) {
            log.warn("Could not load data of player {}", login.player(), e);
            deny(event, login, LOAD_FAILED);
        } catch (TimeoutException e) {
            log.warn("Loading data of player {} took longer than {}", login.player(), loadTimeout);
            deny(event, login, LOAD_TIMED_OUT);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void releaseDeniedLogin(AsyncPlayerPreLoginEvent event) {
        PreparedLogin login = loadedLogins.remove(event);
        if (login != null && event.getLoginResult() != Result.ALLOWED) {
            logins.abandonPending(login);
        }
    }

    private void deny(AsyncPlayerPreLoginEvent event, PreparedLogin login, Component message) {
        // The load keeps running in the background; abandoning makes it unload again.
        logins.abandonPending(login);
        event.disallow(Result.KICK_OTHER, message);
    }
}
