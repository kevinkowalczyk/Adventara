package io.github.kevinkowalczyk.adventara.bukkit.actionbar;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Applies a short priority window to action-bar updates shared by multiple features. */
@Component
public final class ActionbarArbiter {

    private final ConcurrentMap<UUID, ArbitrationWindow> windows = new ConcurrentHashMap<>();
    private final LongSupplier nanoTime;
    private final ObjectProvider<ActionbarBlocker> blockers;

    @Autowired
    public ActionbarArbiter(ObjectProvider<ActionbarBlocker> blockers) {
        this(System::nanoTime, blockers);
    }

    ActionbarArbiter(LongSupplier nanoTime, ObjectProvider<ActionbarBlocker> blockers) {
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
        this.blockers = Objects.requireNonNull(blockers, "blockers");
    }

    /**
     * Claims the action bar for a priority until that priority's hold time has passed; a lower
     * priority waits at most its own maximum wait, so e.g. an ability countdown returns after one
     * second of menu feedback. Higher-priority messages can replace lower-priority messages
     * immediately; a registered
     * {@link ActionbarBlocker} can hold the action bar for longer, e.g. during a conversation.
     *
     * @param playerId player whose action bar will be updated
     * @param priority requesting priority
     * @return whether the caller may display its message
     */
    public boolean tryDisplay(UUID playerId, ActionbarPriority priority) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(priority, "priority");

        if (blockers.stream().anyMatch(blocker -> blocker.blocks(playerId, priority))) {
            return false;
        }
        long now = nanoTime.getAsLong();
        AtomicBoolean allowed = new AtomicBoolean();
        windows.compute(playerId, (ignored, current) -> {
            if (current == null
                    || now - current.lastDisplayNanos() >= priority.waitNanosBehind(current.priority())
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
