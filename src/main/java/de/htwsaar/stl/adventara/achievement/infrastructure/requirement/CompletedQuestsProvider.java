package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusService questStatusService;
    private final QuestService quests;

    @Override
    public void validateRequirement(AchievementRequirement requirement) {
        AchievementRequirementProvider.super.validateRequirement(requirement);
        if (!requirement.getTarget().equals("*")
                && quests.getQuest(requirement.getTarget()) == null) {
            throw new IllegalArgumentException("unknown quest target: " + requirement.getTarget());
        }
    }

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.QUEST_COMPLETED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementRequirement requirement) {
        return getDistinctIdentities(playerId, requirement).orElseThrow().size();
    }

    @Override
    public Optional<Set<String>> getDistinctIdentities(
            UUID playerId, AchievementRequirement requirement) {
        var completed = questStatusService.getQuestsWithStatus(playerId, QuestStatus.COMPLETED);
        return Optional.of(requirement.getTarget().equals("*") ? completed
                        : completed.contains(requirement.getTarget())
                        ? Set.of(requirement.getTarget())
                        : Set.of());
    }
}
