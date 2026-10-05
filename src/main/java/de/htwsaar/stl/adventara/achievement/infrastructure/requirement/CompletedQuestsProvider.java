package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct completed quest IDs from {@link QuestStatusService}.
 *
 * <p>The target is {@code AchievementTarget.QuestId} for one quest or
 * {@code AchievementTarget.All} for all quests. Each completed ID contributes one unit,
 * regardless of repeated completion signals. Progress is derived from quest statuses;
 * this provider does not persist a separate achievement counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusService questStatusService;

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
        if (requirement.getTarget() == AchievementTarget.All.INSTANCE) {
            return Optional.of(completed);
        }
        String questId = ((AchievementTarget.QuestId) requirement.getTarget()).value();
        return Optional.of(completed.contains(questId) ? Set.of(questId) : Set.of());
    }
}
