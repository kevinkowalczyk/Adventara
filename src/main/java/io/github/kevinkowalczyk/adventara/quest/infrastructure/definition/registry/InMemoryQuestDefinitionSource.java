package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.domain.definition.registry.QuestRegistry;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Loads and validates the quest definitions once and keeps them as an immutable snapshot. */
@Component
public class InMemoryQuestDefinitionSource implements QuestDefinitionSource {

    private final Map<QuestId, Quest> quests;

    public InMemoryQuestDefinitionSource(QuestRegistry registry) {
        quests = registry.loadValidatedQuests().stream()
                .collect(Collectors.toUnmodifiableMap(Quest::id, Function.identity()));
    }

    @Override
    public Map<QuestId, Quest> getAll() {
        return quests;
    }
}
