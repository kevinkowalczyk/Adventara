package de.htwsaar.stl.questplugin.quest.database;

import de.htwsaar.stl.questplugin.quest.definition.registry.QuestRegistry;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class QuestsDaoImpl implements QuestsDao {

    private final Map<String, Quest> quests;
    private final Map<String, List<Quest>> questsByNpcId;
    private final Map<String, Quest> deprecatedQuests;
    private final Map<String, Quest> playableQuests;

    public QuestsDaoImpl(QuestRegistry registry) {
        quests = registry
                .loadValidatedQuests()
                .stream()
                .collect(Collectors.toUnmodifiableMap(
                        Quest::getId, Function.identity())
                );

        deprecatedQuests = quests.values()
                .stream()
                .filter(Quest::isDeprecated)
                .collect(Collectors.toUnmodifiableMap(
                        Quest::getId, Function.identity()
                ));

        playableQuests = quests.values()
                .stream()
                .filter(q -> !q.isDeprecated())
                .collect(Collectors.toUnmodifiableMap(
                        Quest::getId, Function.identity()
                ));

        // Inverted Index for more efficient search
        // TODO: make sure theres only ONE npc per Quest (add Rule to validator)
        questsByNpcId = quests.values()
                .stream()
                .filter(quest ->
                        requirementsOf(quest).stream().anyMatch(this::npcRequirement))
                .collect(Collectors.groupingBy(
                        // key: npc name
                        quest -> requirementsOf(quest).stream()
                                .filter(this::npcRequirement)
                                .findFirst()
                                .orElseThrow()
                                .getNpc(),
                        Collectors.toList()
                ));
    }

    @Override
    public List<Quest> getQuestsForNpc(String npcId) {
        return questsByNpcId.getOrDefault(npcId, List.of());
    }

    @Override
    public Map<String, Quest> playableQuests() {
        return Map.copyOf(playableQuests);
    }

    @Override
    public Map<String, Quest> getQuests() {
        return quests;
    }

    @Override
    public Optional<Quest> getQuest(String questKey) {
        return Optional.ofNullable(quests.get(questKey));
    }

    @Override
    public Collection<Requirement> getRequirements(String questKey) {
        return getQuest(questKey)
                .map(Quest::getRequirements)
                .orElse(Collections.emptyList());
    }

    @Override
    public Collection<Objective> getObjectives(String questKey) {
        return getQuest(questKey)
                .map(Quest::getObjectives)
                .orElse(Collections.emptyList());
    }

    @Override
    public Map<String, Quest> deprecatedQuests() {
        return Map.copyOf(deprecatedQuests);
    }

    private boolean npcRequirement(Requirement requirement) {
        return requirement.getType() == RequirementType.TALK_TO_NPC && requirement.getNpc() != null;
    }

    private List<Requirement> requirementsOf(Quest quest) {
        return Optional.ofNullable(quest.getRequirements()).orElse(List.of());
    }
}
