package de.htwsaar.stl.questplugin.quest.database;

import de.htwsaar.stl.questplugin.quest.definition.registry.QuestRegistry;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Repository
class QuestsDaoImpl implements QuestsDao {

    private final Map<String, Quest> quests;
    private final Logger logger;

    public QuestsDaoImpl(QuestRegistry registry, Logger logger) {
        this.logger = logger;
        quests = registry
                .loadValidatedQuests()
                .stream()
                .collect(Collectors.toUnmodifiableMap(Quest::getName, q -> q));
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
}