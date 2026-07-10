package de.htwsaar.stl.questplugin.database.questlist;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.registry.QuestRegistry;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Getter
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
    public Optional<Quest> getQuest(String questName) {
        return Optional.of(quests.get(questName));
    }

    @Override
    public Collection<String> getRequirements(String questName) {
        List<String> requirements = new ArrayList<>();
        Optional<Quest> quest = getQuest(questName);
        if (quest.isPresent()) {
            requirements = quest.get().getRequiredQuests();
        }
        return requirements;
    }

    @Override
    public Collection<Objective> getObjectives(String questName) {
        Collection<Objective> objectives = new ArrayList<>();
        Optional<Quest> quest = getQuest(questName);
        if (quest.isPresent()) {
            objectives = quest.get().getObjectives();
        }
        return objectives;
    }
}
