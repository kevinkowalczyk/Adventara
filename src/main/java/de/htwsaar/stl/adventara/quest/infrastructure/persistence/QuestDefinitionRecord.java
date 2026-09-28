package de.htwsaar.stl.adventara.quest.infrastructure.persistence;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;

public record QuestDefinitionRecord(
        String questKey,
        String questName,
        QuestType questType,
        boolean deprecated
) { }