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
public class CompletedWoodQuestsProvider implements AchievementRequirementProvider {

    private final QuestStatusService questStatusService;
    private final QuestServiceImpl questService;

    @Override
    public int getProgress(UUID player, AchievementRequirement requirement) {
        Set<String> completedQuests = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        int count = 0;

        for (String questName : completedQuests) {

            Quest quest = questService.getQuest(questName);

            if (quest != null) {

                boolean hasWoodObjective = quest.getObjectives()
                        .stream()
                        .anyMatch(objective-> objective.getTarget() == QuestTargetType.WOOD);

                if(hasWoodObjective) {
                    count++;
                }
            }
        }
        return count;
    }

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.WOOD_QUEST_COMPLETED;
    }
}