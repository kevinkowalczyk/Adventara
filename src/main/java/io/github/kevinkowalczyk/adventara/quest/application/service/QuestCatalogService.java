package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.NpcQuestDirectory;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import java.util.AbstractMap;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Serves the startup quest catalogue and its NPC index from one immutable snapshot. */
@Slf4j
@Service
public class QuestCatalogService implements QuestCatalogQuery, NpcQuestDirectory {

    private final Map<QuestId, Quest> quests;
    private final Map<QuestId, Quest> playableQuests;
    private final Map<NpcId, List<Quest>> offersByNpc;
    private final Map<NpcId, List<Quest>> deliveriesByNpc;

    public QuestCatalogService(QuestDefinitionSource definitions) {
        quests = Map.copyOf(definitions.getAll());
        playableQuests = quests.values().stream()
                .filter(quest -> !quest.deprecated())
                .collect(Collectors.toUnmodifiableMap(Quest::id, Function.identity()));
        offersByNpc = indexByNpc(playableQuests.values(), this::offerNpcIds);
        deliveriesByNpc = indexByNpc(playableQuests.values(), this::deliveryNpcIds);

        log.info("Quest catalogue loaded a total of {} quests and {} playable quests.",
                quests.size(), playableQuests.size());
    }

    @Override
    public Optional<Quest> getQuest(QuestId questId) {
        return questId == null ? Optional.empty() : Optional.ofNullable(quests.get(questId));
    }

    @Override
    public Map<QuestId, Quest> playableQuests() {
        return playableQuests;
    }

    @Override
    public Map<QuestId, Quest> allQuests() {
        return quests;
    }

    @Override
    public List<Quest> offersFor(NpcId npcId) {
        return npcId == null ? List.of() : offersByNpc.getOrDefault(npcId, List.of());
    }

    @Override
    public List<Quest> deliveriesFor(NpcId npcId) {
        return npcId == null ? List.of() : deliveriesByNpc.getOrDefault(npcId, List.of());
    }

    private Map<NpcId, List<Quest>> indexByNpc(
            Collection<Quest> quests,
            Function<Quest, Stream<NpcId>> npcIds
    ) {
        return quests.stream()
                .flatMap(quest -> npcIds.apply(quest)
                        .filter(Objects::nonNull)
                        .distinct()
                        .map(id -> new AbstractMap.SimpleImmutableEntry<>(id, quest)))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        LinkedHashMap::new,
                        Collectors.collectingAndThen(
                                Collectors.mapping(Map.Entry::getValue, Collectors.toList()),
                                List::copyOf
                        )
                ));
    }

    private Stream<NpcId> offerNpcIds(Quest quest) {
        return quest.requirements().stream()
                .filter(TalkToNpcRequirement.class::isInstance)
                .map(TalkToNpcRequirement.class::cast)
                .map(TalkToNpcRequirement::npcId);
    }

    private Stream<NpcId> deliveryNpcIds(Quest quest) {
        return quest.objectives().stream()
                .filter(DeliveryObjective.class::isInstance)
                .map(DeliveryObjective.class::cast)
                .map(DeliveryObjective::npcId);
    }
}
