package de.htwsaar.stl.questplugin.database.quest.status;

import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.service.status.QuestStatus;

import java.util.UUID;

public record QuestStatusSqlRecord(UUID player, String questName, QuestStatus questStatus, QuestTargetType questTargetType) {
}
