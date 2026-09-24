package de.htwsaar.stl.questplugin.quest.service;

import de.htwsaar.stl.questplugin.quest.database.QuestsDao;
import de.htwsaar.stl.questplugin.quest.model.*;
import de.htwsaar.stl.questplugin.quest.model.objective.DeliveryObjective;
import de.htwsaar.stl.questplugin.quest.model.requirement.TalkToNpcRequirement;
import org.springframework.stereotype.Service;

import java.util.AbstractMap;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class NpcQuestIndexImpl implements NpcQuestIndex {

    private final Map<String, List<Quest>> offersByNpc;
    private final Map<String, List<Quest>> deliveriesByNpc;

    public NpcQuestIndexImpl(QuestsDao questsDao) {
        Collection<Quest> quests = questsDao.playableQuests().values();
        offersByNpc = indexByNpc(quests, this::offerNpcIds);
        deliveriesByNpc = indexByNpc(quests, this::deliveryNpcIds);
    }

    @Override
    public List<Quest> getEligibleOffers(String npcId) {
        return npcId == null
                ? List.of()
                : offersByNpc.getOrDefault(npcId, List.of());
    }

    @Override
    public List<Quest> getDeliveryQuests(String npcId) {
        return npcId == null
                ? List.of()
                : deliveriesByNpc.getOrDefault(npcId, List.of());
    }

    private Map<String, List<Quest>> indexByNpc(
            Collection<Quest> quests,
            Function<Quest, Stream<String>> npcIds
    ) {
        return quests.stream()
                .flatMap(quest -> npcIds.apply(quest)
                        .filter(Objects::nonNull)
                        .filter(id -> !id.isBlank())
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

    private Stream<String> offerNpcIds(Quest quest) {
        return quest.getRequirements().stream()
                .filter(TalkToNpcRequirement.class::isInstance)
                .map(TalkToNpcRequirement.class::cast)
                .map(TalkToNpcRequirement::npc);
    }

    private Stream<String> deliveryNpcIds(Quest quest) {
        return quest.getObjectives().stream()
                .filter(DeliveryObjective.class::isInstance)
                .map(DeliveryObjective.class::cast)
                .map(DeliveryObjective::npc);
    }
}
