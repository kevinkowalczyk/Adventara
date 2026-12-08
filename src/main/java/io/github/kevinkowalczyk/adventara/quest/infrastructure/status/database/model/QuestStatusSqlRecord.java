package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;

import java.util.UUID;

public record QuestStatusSqlRecord(UUID player, QuestId questId, QuestStatus questStatus, QuestType questType) {
}
