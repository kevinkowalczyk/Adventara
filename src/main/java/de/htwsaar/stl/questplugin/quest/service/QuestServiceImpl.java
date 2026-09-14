package de.htwsaar.stl.questplugin.quest.service;

import de.htwsaar.stl.questplugin.quest.database.QuestsDao;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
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

    @PostConstruct
    private void postConstruct() {
        log.info("QuestService registered, loaded {} quests", questsDao.getQuests().size());
    }

    @Override
    public Map<String, Quest> getAllQuests() {
        return questsDao.getQuests();
    }

    @Override
    public Quest getQuest(String name) {
        return questsDao.getQuest(name).orElse(null);
    }

    public Collection<Requirement> getRequirements(String questName) {
        return questsDao.getRequirements(questName);
    }

    @Override
    public List<Quest> getEligibleOffers(String npcId) {
        return npcId == null ? List.of() : questsDao.getQuestsForNpc(npcId);
    }
}