package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import io.github.kevinkowalczyk.adventara.skills.bukkit.progressbar.BossBarTracker;
import io.github.kevinkowalczyk.adventara.skills.domain.events.ExperienceGainEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;

/** Records skill feedback callbacks without suppressing real MockBukkit player behavior. */
public final class RecordingBossBarTracker extends BossBarTracker {

    private final List<ExperienceGainEvent> updates = new ArrayList<>();
    private final List<UUID> removed = new ArrayList<>();

    public RecordingBossBarTracker() {
        super(null, null);
    }

    @Override
    public void queueUpdate(Player player, ExperienceGainEvent event) {
        updates.add(event);
    }

    @Override
    public void removePlayer(UUID playerId) {
        removed.add(playerId);
    }

    public List<ExperienceGainEvent> updates() {
        return List.copyOf(updates);
    }

    public List<UUID> removed() {
        return List.copyOf(removed);
    }
}
