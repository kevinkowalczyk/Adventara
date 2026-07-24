package de.htwsaar.stl.questplugin.status.database.model;

import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;

import java.util.UUID;

public record QuestStatusSqlRecord(UUID player, String questName, QuestStatus questStatus, QuestTargetType questTargetType) {
}
