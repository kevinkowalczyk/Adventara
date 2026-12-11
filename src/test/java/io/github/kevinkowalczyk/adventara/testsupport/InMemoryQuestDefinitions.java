package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Deterministic quest definitions for tests that do not exercise the YAML loader itself.
 */
public final class InMemoryQuestDefinitions implements QuestDefinitionSource {

    private final Map<QuestId, Quest> quests;

    public InMemoryQuestDefinitions(Collection<Quest> quests) {
        this.quests = quests.stream()
                .collect(Collectors.toUnmodifiableMap(Quest::id, Function.identity()));
    }

    /** Builds the production catalogue over the supplied definitions. */
    public static QuestCatalogService catalogOf(Collection<Quest> quests) {
        return new QuestCatalogService(new InMemoryQuestDefinitions(quests));
    }

    @Override
    public Map<QuestId, Quest> getAll() {
        return quests;
    }
}
