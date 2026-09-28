package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.minecraft.questmenu.filter.QuestScopeFilter;
import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestViewAssembler;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Availability;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.PlayerQuestScopeService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestGuiService {

    private final PlayerQuestScopeService questScopeService;
    private final QuestStatusCache statusCache;
    private final QuestService questService;
    private final QuestViewAssembler viewAssembler;

    public void renderMenu(QuestGuiMenu menu, UUID player) {
        Map<String, QuestStatus> statuses = statusCache.getAll(player);
        Map<String, Quest> quests = getAvailableQuests(player, menu.getScopeFilter());
        Set<String> visibleDialogueQuests = questScopeService.getDialogueQuestNames(player);

        List<Quest> visibleQuests = quests.values().stream()
                .filter(quest -> quest.getMethod() != Availability.DIALOGUE
                        || visibleDialogueQuests.contains(quest.getId()))
                .toList();
        menu.render(viewAssembler.assemble(player, visibleQuests, statuses, Optional.empty()));
    }

    private Map<String, Quest> getAvailableQuests(UUID player, QuestScopeFilter scopeFilter) {
        return switch (scopeFilter) {
            case CURRENT -> getQuests(questScopeService.getCurrentQuestNames(player));
            case CURRENT_CAMPAIGN -> getQuests(questScopeService.getTrackedCampaignQuestNames(player));
            case ALL_ACTIVE -> getQuests(questScopeService.getAllActiveQuestNames(player));
            case STANDALONE -> getQuests(questScopeService.getStandaloneQuestNames());
        };
    }

    private Map<String, Quest> getQuests(Collection<String> questKeys) {
        return questKeys.stream()
                .map(questService::getQuest)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        Quest::getId,
                        Function.identity(),
                        (first, second) -> first,
                        LinkedHashMap::new
                ));
    }

}
