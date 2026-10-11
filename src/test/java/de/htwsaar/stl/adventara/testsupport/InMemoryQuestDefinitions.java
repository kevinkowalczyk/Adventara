package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.quest.application.port.QuestDefinitionSource;
import de.htwsaar.stl.adventara.quest.application.service.QuestCatalogService;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Deterministic quest definitions for tests that do not exercise the YAML loader itself.
 */
public final class InMemoryQuestDefinitions implements QuestDefinitionSource {

    private final Map<String, Quest> quests;

    public InMemoryQuestDefinitions(Collection<Quest> quests) {
        this.quests = quests.stream()
                .collect(Collectors.toUnmodifiableMap(Quest::getId, Function.identity()));
    }

    /** Builds the production catalogue over the supplied definitions. */
    public static QuestCatalogService catalogOf(Collection<Quest> quests) {
        return new QuestCatalogService(new InMemoryQuestDefinitions(quests));
    }

    @Override
    public Map<String, Quest> getAll() {
        return quests;
    }
}
