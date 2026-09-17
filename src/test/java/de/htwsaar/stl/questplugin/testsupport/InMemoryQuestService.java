package de.htwsaar.stl.questplugin.testsupport;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.service.QuestService;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Deterministic quest definitions for integration tests that do not exercise
 * the YAML loader itself.
 */
public final class InMemoryQuestService implements QuestService {

    private final Map<String, Quest> quests;

    public InMemoryQuestService(Collection<Quest> quests) {
        this.quests = quests.stream()
                .collect(Collectors.toUnmodifiableMap(Quest::getId, quest -> quest));
    }

    @Override
    public Map<String, Quest> getAllQuests() {
        return quests;
    }

    @Override
    public Quest getQuest(String questKey) {
        return quests.get(questKey);
    }

    @Override
    public Collection<Requirement> getRequirements(String questName) {
        Quest quest = quests.get(questName);
        return quest == null ? List.of() : quest.getRequirements();
    }

    @Override
    public List<Quest> getEligibleOffers(String npcId) {
        return List.of();
    }
}
