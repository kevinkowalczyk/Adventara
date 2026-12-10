package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct completed quest IDs of one category from {@link QuestStatusQuery}.
 *
 * <p>The required {@code AchievementTarget.QuestCategory} selects the {@link QuestType};
 * {@link QuestCatalogQuery} supplies each quest's classification. Each matching completed ID
 * contributes one unit. Aggregate targets are unsupported. Progress is derived from the
 * existing quest catalogue and player statuses, without a separate persisted counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedQuestCategoriesProvider implements AchievementRequirementProvider {
    private final QuestStatusQuery statuses;
    private final QuestCatalogQuery quests;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.QUEST_CATEGORY_COMPLETED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        return getDistinctIdentities(playerId, key).orElseThrow().size();
    }

    @Override
    public Optional<Set<String>> getDistinctIdentities(
            UUID playerId, AchievementProgressKey key) {
        if (!(key.target() instanceof AchievementTarget.QuestCategory category)) {
            throw new IllegalArgumentException("Not a quest category measurement: " + key);
        }
        Set<String> completedQuestIds = statuses.keysWithStatus(
                playerId, QuestStatus.COMPLETED).stream()
                .filter(questId -> quests.getQuest(questId)
                        .filter(quest -> quest.questType() == category.value())
                        .isPresent())
                .map(QuestId::value)
                .collect(Collectors.toSet());
        return Optional.of(completedQuestIds);
    }
}
