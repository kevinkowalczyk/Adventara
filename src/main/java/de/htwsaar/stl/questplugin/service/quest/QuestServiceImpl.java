package de.htwsaar.stl.questplugin.service.quest;

import de.htwsaar.stl.questplugin.database.quest.list.QuestsDao;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QuestServiceImpl implements QuestService {

    private final QuestsDao questsDao;

    public Map<String, Quest> getAllQuests() {
        return questsDao.getQuests();
    }

    public Collection<String> getRequirements(String questName) {
        return questsDao.getRequirements(questName);
    }
}
