package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusService questStatusService;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.QUEST_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return getDistinctIdentities(player, requirement).orElseThrow().size();
    }
    @Override public Optional<Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        var completed = questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);
        return java.util.Optional.of(requirement.getTarget().equals("*") ? completed
                : completed.contains(requirement.getTarget()) ? java.util.Set.of(requirement.getTarget()) : java.util.Set.of());
    }
}
