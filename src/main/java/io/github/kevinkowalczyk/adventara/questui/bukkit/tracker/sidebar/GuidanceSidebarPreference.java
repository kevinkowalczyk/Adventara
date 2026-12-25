package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar;

import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.quest.domain.events.tracking.GuidanceSidebarPreferenceChangedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.Objects;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.springframework.stereotype.Component;

/** Stores the player's story-sidebar preference in their persistent data container. */
@Component
public final class GuidanceSidebarPreference implements GuidanceSidebarControl {

    static final String KEY = "story_sidebar";

    private final NamespacedKey key;
    private final DomainEventPublisher eventPublisher;

    public GuidanceSidebarPreference(DomainEventPublisher eventPublisher) {
        this.key = new NamespacedKey("adventara", KEY);
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    }

    /** Reads the stored preference; missing values default to enabled. */
    @Override
    public boolean enabled(Player player) {
        Byte stored = player.getPersistentDataContainer().get(key, PersistentDataType.BYTE);
        return isEnabledValue(stored);
    }

    /** Stores the preference and requests a sidebar refresh when its value changes. */
    @Override
    public void setEnabled(Player player, boolean enabled) {
        boolean previous = enabled(player);
        if (previous == enabled) {
            return;
        }

        player.getPersistentDataContainer().set(
                key, PersistentDataType.BYTE, enabled ? (byte) 1 : (byte) 0);
        eventPublisher.publish(new GuidanceSidebarPreferenceChangedEvent(player.getUniqueId()));
    }

    static boolean isEnabledValue(Byte stored) {
        return stored == null || stored != 0;
    }
}
