package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CompletedQuestsProvider implements AchievementRequirementProvider {

    private final QuestStatusService questStatusService;

    @Override
    public int getProgress(UUID player, AchievementRequirement requirement) {
        var completed = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);
        return requirement.getTarget().equals("*") ? completed.size()
                : completed.contains(requirement.getTarget()) ? 1 : 0;
    }

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.QUEST_COMPLETED;
    }
}