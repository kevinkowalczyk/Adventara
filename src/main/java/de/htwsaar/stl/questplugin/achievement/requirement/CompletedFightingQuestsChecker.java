package de.htwsaar.stl.questplugin.achievement.requirement;

import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirementType;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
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
public class CompletedFightingQuestsChecker implements AchievementRequirementChecker {

    private final QuestStatusService questStatusService;
    private final QuestServiceImpl questService;

    @Override
    public boolean isRequirementMet(UUID player, AchievementRequirement requirement) {

        int count = 0;

        Set<String> completedQuests = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        for(String questName : completedQuests) {

            Quest quest  = questService.getQuest(questName);

            if (quest != null && quest.getQuestType() == QuestType.FIGHTING) {
                count++;

                if (count >= requirement.getAmount()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    // sagt welchen Achievement requirement type es überprüfen kann
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.FIGHTING_QUEST_COMPLETED;
    }
}
