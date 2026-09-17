package de.htwsaar.stl.questplugin.quest.database;

import de.htwsaar.stl.questplugin.quest.enums.QuestType;

public record QuestDefinitionRecord(
        String questKey,
        String questName,
        QuestType questType,
        boolean deprecated
) { }