package de.htwsaar.stl.adventara.bukkit.gui;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Applies a short priority window to action-bar updates shared by multiple features. */
@Component
public final class ActionbarArbiter {
    private static final long PRIORITY_WINDOW_NANOS = Duration.ofSeconds(1).toNanos();

    private final ConcurrentMap<UUID, ArbitrationWindow> windows = new ConcurrentHashMap<>();
    private final LongSupplier nanoTime;

    @Autowired
    public ActionbarArbiter() {
        this(System::nanoTime);
    }

    ActionbarArbiter(LongSupplier nanoTime) {
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
    }

    /**
     * Claims the action bar for a priority during the current one-second window.
     * Higher-priority messages can replace lower-priority messages immediately.
     *
     * @param playerId player whose action bar will be updated
     * @param priority requesting priority
     * @return whether the caller may display its message
     */
    public boolean tryDisplay(UUID playerId, ActionbarPriority priority) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(priority, "priority");

        long now = nanoTime.getAsLong();
        AtomicBoolean allowed = new AtomicBoolean();
        windows.compute(playerId, (ignored, current) -> {
            if (current == null
                    || now - current.lastDisplayNanos() >= PRIORITY_WINDOW_NANOS
                    || priority.rank() >= current.priority().rank()) {
                allowed.set(true);
                return new ArbitrationWindow(priority, now);
            }
            return current;
        });
        return allowed.get();
    }

    /** Removes retained arbitration state after a player disconnects. */
    public void forget(UUID playerId) {
        windows.remove(Objects.requireNonNull(playerId, "playerId"));
    }

    private record ArbitrationWindow(ActionbarPriority priority, long lastDisplayNanos) {
    }
}
