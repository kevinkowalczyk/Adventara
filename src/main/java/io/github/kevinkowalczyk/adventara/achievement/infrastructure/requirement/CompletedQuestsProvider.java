package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct completed quest IDs from {@link QuestStatusQuery}.
 *
 * <p>The target is {@code AchievementTarget.QuestId} for one quest or
 * {@code AchievementTarget.All} for all quests. Each completed ID contributes one unit,
 * regardless of repeated completion signals. Progress is derived from quest statuses;
 * this provider does not persist a separate achievement counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusQuery questStatuses;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.QUEST_COMPLETED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        return getDistinctIdentities(playerId, key).orElseThrow().size();
    }

    @Override
    public Optional<Set<String>> getDistinctIdentities(
            UUID playerId, AchievementProgressKey key) {
        Set<String> completed = questStatuses.keysWithStatus(playerId, QuestStatus.COMPLETED).stream()
                .map(QuestId::value)
                .collect(Collectors.toUnmodifiableSet());
        return switch (key.target()) {
            case AchievementTarget.All ignored -> Optional.of(completed);
            case AchievementTarget.QuestId quest ->
                    Optional.of(completed.contains(quest.value())
                            ? Set.of(quest.value()) : Set.of());
            default -> throw new IllegalArgumentException("Not a quest measurement: " + key);
        };
    }
}
