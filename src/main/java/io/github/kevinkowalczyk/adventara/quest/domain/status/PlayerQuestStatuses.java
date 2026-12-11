package io.github.kevinkowalczyk.adventara.quest.domain.status;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Immutable snapshot of one player's quest statuses. */
public record PlayerQuestStatuses(UUID player, Map<QuestId, QuestStatus> statuses) {

    public PlayerQuestStatuses {
        Objects.requireNonNull(player, "player");
        statuses = Map.copyOf(statuses);
    }

    public static PlayerQuestStatuses empty(UUID player) {
        return new PlayerQuestStatuses(player, Map.of());
    }

    public Optional<QuestStatus> statusOf(QuestId questId) {
        return Optional.ofNullable(statuses.get(questId));
    }

    public boolean isEmpty() {
        return statuses.isEmpty();
    }
}
