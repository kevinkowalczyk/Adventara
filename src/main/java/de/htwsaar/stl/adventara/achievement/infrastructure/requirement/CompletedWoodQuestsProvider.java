package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CompletedWoodQuestsProvider implements AchievementRequirementProvider {

    private final QuestStatusService questStatusService;
    private final QuestService questService;

    @Override
    public int getProgress(UUID player, AchievementRequirement requirement) {
        Set<String> completed = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        int count = 0;

        for (String questKey : completed) {

            Quest quest = questService.getQuest(questKey);

            if (quest != null) {

                boolean hasWoodObjective = quest.getObjectives()
                        .stream()
                        .anyMatch(objective -> objective instanceof ProgressObjective progress
                                && progress.target() == QuestTargetType.WOOD);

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
