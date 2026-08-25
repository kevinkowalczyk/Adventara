package de.htwsaar.stl.questplugin.achievement.requirement;

import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirementType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestServiceImpl;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CompletedWoodQuestsChecker implements AchievementRequirementChecker{

    private final QuestStatusService questStatusService;
    private final QuestServiceImpl questService;

    @Override
    public boolean isRequirementMet(UUID player , AchievementRequirement requirement) {

        int count = 0;
        Set<String> completedQuests = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        for(String questName : completedQuests) {

            Quest quest = questService.getQuest(questName);

            if (quest != null) {

                boolean hasWoodObjective = quest.getObjectives()
                        .stream()
                        .anyMatch(objective-> objective.getTarget() == QuestTargetType.WOOD);

                if(hasWoodObjective) {
                    count++;

                    if (count >= requirement.getAmount()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.WOOD_QUEST_COMPLETED;
    }
}

