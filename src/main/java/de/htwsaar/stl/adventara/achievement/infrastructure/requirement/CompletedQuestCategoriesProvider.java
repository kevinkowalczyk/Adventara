package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct completed quest IDs of one category from {@link QuestStatusService}.
 *
 * <p>The required {@code AchievementTarget.QuestCategory} selects the {@link QuestType};
 * {@link QuestCatalogQuery} supplies each quest's classification. Each matching completed ID
 * contributes one unit. Aggregate targets are unsupported. Progress is derived from the
 * existing quest catalogue and player statuses, without a separate persisted counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedQuestCategoriesProvider implements AchievementRequirementProvider {
    private final QuestStatusService statuses;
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
        Set<String> completedQuestIds = statuses.getQuestsWithStatus(
                playerId, QuestStatus.COMPLETED).stream()
                .filter(questId -> quests.getQuest(questId)
                        .filter(quest -> quest.getQuestType() == category.value())
                        .isPresent())
                .collect(Collectors.toSet());
        return Optional.of(completedQuestIds);
    }
}
