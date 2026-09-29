package de.htwsaar.stl.adventara.quest.infrastructure.persistence;

import de.htwsaar.stl.adventara.quest.domain.definition.registry.QuestRegistry;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class QuestsDaoImpl implements QuestsDao {

    private final Map<String, Quest> quests;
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
    }

    @Override
    public Map<String, Quest> playableQuests() {
        return Map.copyOf(playableQuests);
    }

    @Override
    public Map<String, Quest> getQuests() {
        return Map.copyOf(quests);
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
}
