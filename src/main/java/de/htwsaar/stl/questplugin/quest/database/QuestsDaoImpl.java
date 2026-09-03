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

    public QuestsDaoImpl(QuestRegistry registry) {
        quests = registry
                .loadValidatedQuests()
                .stream()
                .collect(Collectors.toUnmodifiableMap(
                        Quest::getName, Function.identity())
                );

        System.out.println(quests);

        // Inverted Index for more efficient search
        // TODO: make sure theres only ONE npc per Quest (add Rule to validator)
        questsByNpcId = quests.values()
                .stream()
                .filter(quest ->
                        quest.getRequirements().stream().anyMatch(this::npcRequirement))
                .collect(Collectors.groupingBy(
                        // key: npc name
                        quest -> quest.getRequirements().stream()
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
    public Map<String, Quest> getQuests() {
        return quests;
    }

    @Override
    public Optional<Quest> getQuest(String questName) {
        return Optional.ofNullable(quests.get(questName));
    }

    @Override
    public Collection<Requirement> getRequirements(String questName) {
        return getQuest(questName)
                .map(Quest::getRequirements)
                .orElse(Collections.emptyList());
    }

    @Override
    public Collection<Objective> getObjectives(String questName) {
        return getQuest(questName)
                .map(Quest::getObjectives)
                .orElse(Collections.emptyList());
    }

    private boolean npcRequirement(Requirement requirement) {
        return requirement.getType() == RequirementType.TALK_TO_NPC && requirement.getNpc() != null;
    }
}