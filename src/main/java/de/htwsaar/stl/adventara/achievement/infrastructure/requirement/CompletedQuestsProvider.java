package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusService questStatusService;
    private final QuestService quests;
    @Override public void validateRequirement(AchievementRequirement requirement) {
        AchievementRequirementProvider.super.validateRequirement(requirement);
        if (!requirement.getTarget().equals("*") && quests.getQuest(requirement.getTarget()) == null)
            throw new IllegalArgumentException("unknown quest target: " + requirement.getTarget());
    }
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.QUEST_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return getDistinctIdentities(player, requirement).orElseThrow().size();
    }
    @Override public Optional<Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        var completed = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);
        return Optional.of(requirement.getTarget().equals("*") ? completed
                : completed.contains(requirement.getTarget()) ? Set.of(requirement.getTarget()) : Set.of());
    }
}
