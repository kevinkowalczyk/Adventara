package de.htwsaar.stl.questplugin.minecraft.menu;

import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestGuiService {

    private final QuestStatusCache statusCache;
    private final QuestService questService;
    private final QuestProgressService progressService;

    public void renderMenu(QuestGuiMenu menu, UUID player) {

        Map<String, QuestStatus> statuses = statusCache.getAll(player);

        Set<String> completedQuests = statuses
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        menu.render(
                questService.getAllQuests(),
                statuses,
                progressService.getQuestProgress(player),
                completedQuests
        );
    }

    public Quest getQuest(String questName) {
        return questService.getQuest(questName);
    }
}