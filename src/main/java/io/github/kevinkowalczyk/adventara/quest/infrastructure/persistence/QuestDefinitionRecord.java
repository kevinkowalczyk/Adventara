package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;

public record QuestDefinitionRecord(
        String questKey,
        String questName,
        QuestType questType,
        boolean deprecated
) { }