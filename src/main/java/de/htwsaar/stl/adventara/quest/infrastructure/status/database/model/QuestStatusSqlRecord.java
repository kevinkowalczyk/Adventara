package de.htwsaar.stl.adventara.quest.infrastructure.status.database.model;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;

import java.util.UUID;

public record QuestStatusSqlRecord(UUID player, String questKey, QuestStatus questStatus, QuestType questType) {
}
