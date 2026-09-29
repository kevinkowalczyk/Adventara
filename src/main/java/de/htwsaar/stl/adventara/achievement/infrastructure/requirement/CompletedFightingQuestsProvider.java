package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CompletedFightingQuestsProvider implements AchievementRequirementProvider {

    private final QuestStatusService questStatusService;
    private final QuestService questService;

    @Override
    public int getProgress(UUID player, AchievementRequirement requirement) {
        Set<String> completedQuests = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        int count = 0;

        for(String questName : completedQuests) {

            Quest quest  = questService.getQuest(questName);

            if (quest != null && quest.getQuestType() == QuestType.FIGHTING) {
                count++;
            }
        }
        return count;
    }

    @Override
    // sagt welchen Achievement requirement type es überprüfen kann
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.FIGHTING_QUEST_COMPLETED;
    }
}