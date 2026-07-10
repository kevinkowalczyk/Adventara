package de.htwsaar.stl.questplugin.database.quest.list;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.registry.QuestRegistry;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class QuestsDaoImpl implements QuestsDao {

    private final Map<String, Quest> quests;
    private final QuestRegistry registry;

    public QuestsDaoImpl(QuestRegistry registry) {
        this.registry = registry;
        try {
            quests = registry
                    .loadValidatedQuests()
                    .stream()
                    .collect(Collectors.toUnmodifiableMap(Quest::getName, q -> q));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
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
    public Collection<String> getRequirements(String questName) {
        return getQuest(questName)
                .map(Quest::getRequiredQuests)
                .orElse(Collections.emptyList());
    }

    @Override
    public Collection<Objective> getObjectives(String questName) {
        return getQuest(questName)
                .map(Quest::getObjectives)
                .orElse(Collections.emptyList());
    }
}