package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.springframework.stereotype.Component;

/**
 * Stores the player's manual sidebar pins in pin order in their persistent data container, so
 * they survive a relog. Must be used in the player's context.
 */
@Component
public final class QuestPinStorage {

    static final String KEY = "sidebar_pins";

    private final NamespacedKey key = new NamespacedKey("adventara", KEY);

    /** @return the stored quest ids in pin order; empty if nothing was stored */
    public List<QuestId> load(Player player) {
        List<String> stored = player.getPersistentDataContainer()
                .get(key, PersistentDataType.LIST.strings());
        if (stored == null) {
            return List.of();
        }
        // Blank entries cannot come from save(); skip them instead of failing the whole sidebar.
        return stored.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(QuestId::of)
                .toList();
    }

    public void save(Player player, List<QuestId> questIds) {
        if (questIds.isEmpty()) {
            player.getPersistentDataContainer().remove(key);
            return;
        }
        player.getPersistentDataContainer().set(key, PersistentDataType.LIST.strings(), questIds.stream().map(QuestId::value).toList());
    }
}
