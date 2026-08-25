package de.htwsaar.stl.questplugin.achievement.requirement;

import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirementType;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CompletedQuestsChecker implements AchievementRequirementChecker {

    private final QuestStatusService questStatusService;

    @Override
    public boolean isRequirementMet(UUID player, AchievementRequirement requirement) {
        Set<String> completedQuests = questStatusService.
                getQuestsWithStatus(player, QuestStatus.COMPLETED);

        return completedQuests.size() >= requirement.getAmount();

    }

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.QUEST_COMPLETED;
    }
}
