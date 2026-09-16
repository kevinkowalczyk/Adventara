package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.minecraft.questmenu.filter.QuestScopeFilter;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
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

    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;
    private final QuestStatusCache statusCache;
    private final QuestService questService;
    private final QuestProgressService progressService;
    private final SkillProgressionService skillService;

    public void renderMenu(QuestGuiMenu menu, UUID player) {
        Map<String, QuestStatus> statuses = statusCache.getAll(player);
        RequirementContext context = createRequirementContext(player, statuses);
        Map<String, Quest> quests = getAvailableQuests(player, menu.getScopeFilter());

        render(menu, quests, statuses, context, player);
    }

    private Map<String, Quest> getAvailableQuests(UUID player, QuestScopeFilter scopeFilter) {
        return switch (scopeFilter) {
            case CURRENT -> currentCampaignAndStandaloneQuests(player);
            case CURRENT_CAMPAIGN -> trackedCampaignQuests(player);
            case ALL_ACTIVE -> getQuests(campaignService.getPlayableQuestNames(player));
            case STANDALONE -> getQuests(campaignRepository.getStandaloneQuestNames());
        };
    }

    private Map<String, Quest> currentCampaignAndStandaloneQuests(UUID player) {
        Map<String, Quest> quests = new LinkedHashMap<>(getQuests(
                campaignRepository.getStandaloneQuestNames()
        ));

        quests.putAll(trackedCampaignQuests(player));

        return quests;
    }

    private Map<String, Quest> trackedCampaignQuests(UUID player) {
        return campaignService.getTrackedCampaign(player)
                .map(campaignRepository::getQuestNames)
                .map(this::getQuests)
                .orElseGet(Map::of);
    }

    private Map<String, Quest> getQuests(Collection<String> questNames) {
        return questNames.stream()
                .map(questService::getQuest)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        Quest::getName,
                        Function.identity(),
                        (first, second) -> first,
                        LinkedHashMap::new
                ));
    }

    private RequirementContext createRequirementContext(
            UUID player,
            Map<String, QuestStatus> statuses
    ) {
        Set<String> completedQuests = statuses.entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        List<Skill> skills = skillService.getSkills(player);

        return new RequirementContext(
                completedQuests,
                skills,
                Optional.empty()
        );
    }

    private void render(
            QuestGuiMenu menu,
            Map<String, Quest> quests,
            Map<String, QuestStatus> statuses,
            RequirementContext context,
            UUID player
    ) {
        menu.render(
                quests,
                statuses,
                progressService.getQuestProgress(player),
                context
        );
    }
}
