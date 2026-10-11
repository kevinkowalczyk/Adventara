package de.htwsaar.stl.adventara.quest.infrastructure.service;

import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestDirectory;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Legacy facade over the catalogue ports until all callers use them directly. */
@Service
@RequiredArgsConstructor
public class QuestServiceImpl implements QuestService {

    private final QuestCatalogQuery catalog;
    private final NpcQuestDirectory npcQuests;

    @Override
    public Map<String, Quest> getAllQuests() {
        return catalog.allQuests();
    }

    @Override
    public Map<String, Quest> getPlayableQuests() {
        return catalog.playableQuests();
    }

    @Override
    public Quest getQuest(String key) {
        return catalog.getQuest(key).orElse(null);
    }

    @Override
    public Collection<Requirement> getRequirements(String key) {
        return catalog.getQuest(key).map(Quest::getRequirements).orElse(List.of());
    }

    @Override
    public List<Quest> getEligibleOffers(String npcId) {
        return npcQuests.offersFor(npcId);
    }

    @Override
    public List<Quest> getDeliveryQuests(String npcId) {
        return npcQuests.deliveriesFor(npcId);
    }
}
