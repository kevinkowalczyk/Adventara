package de.htwsaar.stl.questplugin.quest.service;

import de.htwsaar.stl.questplugin.quest.database.QuestsDao;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.logging.Logger;

@Service
@RequiredArgsConstructor
public class QuestServiceImpl implements QuestService {

    private final QuestsDao questsDao;
    private final Logger logger;

    @PostConstruct
    private void postConstruct() {
        logger.info("QuestService registered, loaded " + questsDao.getQuests().size() + " quests");
    }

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
}