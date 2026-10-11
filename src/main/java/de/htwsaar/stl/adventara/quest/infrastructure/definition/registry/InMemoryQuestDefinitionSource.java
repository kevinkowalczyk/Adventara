package de.htwsaar.stl.adventara.quest.infrastructure.definition.registry;

import de.htwsaar.stl.adventara.quest.application.port.QuestDefinitionSource;
import de.htwsaar.stl.adventara.quest.domain.definition.registry.QuestRegistry;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Loads and validates the quest definitions once and keeps them as an immutable snapshot. */
@Component
public class InMemoryQuestDefinitionSource implements QuestDefinitionSource {

    private final Map<String, Quest> quests;

    public InMemoryQuestDefinitionSource(QuestRegistry registry) {
        quests = registry.loadValidatedQuests().stream()
                .collect(Collectors.toUnmodifiableMap(Quest::getId, Function.identity()));
    }

    @Override
    public Map<String, Quest> getAll() {
        return quests;
    }
}
