package de.htwsaar.stl.questplugin.achievement.requirement;

import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirementType;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CompletedQuestsProvider implements AchievementRequirementProvider {

    private final QuestStatusService questStatusService;

    @Override
    public int getProgress(UUID player, AchievementRequirement requirement) {
        return questStatusService
                .getQuestsWithStatus(player, QuestStatus.COMPLETED)
                .size();
    }

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.QUEST_COMPLETED;
    }
}