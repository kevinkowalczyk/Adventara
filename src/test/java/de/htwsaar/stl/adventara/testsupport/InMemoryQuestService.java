package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Deterministic quest definitions for integration tests that do not exercise
 * the YAML loader itself.
 */
public final class InMemoryQuestService implements QuestService {

    private final Map<String, Quest> quests;
    private final Map<String, Quest> deprecatedQuests;

    public InMemoryQuestService(Collection<Quest> quests) {
        this.quests = quests.stream()
                .collect(Collectors.toUnmodifiableMap(Quest::getId, Function.identity()));

        deprecatedQuests = this.quests.values()
                .stream()
                .filter(Quest::isDeprecated)
                .collect(Collectors.toUnmodifiableMap(
                        Quest::getId, Function.identity()
                ));
    }

    @Override
    public Map<String, Quest> getAllQuests() {
        return Map.copyOf(quests);
    }

    @Override
    public Map<String, Quest> getPlayableQuests() {
        return quests;
    }

    @Override
    public Quest getQuest(String questKey) {
        return quests.get(questKey);
    }

    @Override
    public Map<String, Quest> getDeprecatedQuests() {
        return Map.copyOf(deprecatedQuests);
    }

    @Override
    public Collection<Requirement> getRequirements(String questKey) {
        Quest quest = quests.get(questKey);
        return quest == null ? List.of() : quest.getRequirements();
    }

    @Override
    public List<Quest> getEligibleOffers(String npcId) {
        return List.of();
    }

    @Override
    public List<Quest> getDeliveryQuests(String npcId) {
        return List.of();
    }
}
