package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;

public record QuestDefinitionRecord(
        QuestId questId,
        String questName,
        QuestType questType,
        boolean deprecated
) { }