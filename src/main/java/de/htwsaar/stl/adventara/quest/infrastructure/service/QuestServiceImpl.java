package de.htwsaar.stl.adventara.quest.infrastructure.service;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.service.NpcQuestIndex;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestsDao;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestServiceImpl implements QuestService {

    private final QuestsDao questsDao;
    private final NpcQuestIndex npcQuestIndex;

    @PostConstruct
    private void postConstruct() {
        log.info(
                "QuestService registered, loaded a total of {} quests and {} playable quests.",
                questsDao.getQuests().size(),
                questsDao.playableQuests().size()
        );
    }

    @Override
    public Map<String, Quest> getAllQuests() {
        return questsDao.getQuests();
    }

    @Override
    public Map<String, Quest> getPlayableQuests() {
        return questsDao.playableQuests();
    }

    @Override
    public Quest getQuest(String key) {
        return questsDao.getQuest(key).orElse(null);
    }

    @Override
    public Map<String, Quest> getDeprecatedQuests() {
        return questsDao.deprecatedQuests();
    }

    @Override
    public Collection<Requirement> getRequirements(String key) {
        return questsDao.getRequirements(key);
    }

    @Override
    public List<Quest> getEligibleOffers(String npcId) {
        return npcQuestIndex.getEligibleOffers(npcId);
    }

    @Override
    public List<Quest> getDeliveryQuests(String npcId) {
        return npcQuestIndex.getDeliveryQuests(npcId);
    }
}
