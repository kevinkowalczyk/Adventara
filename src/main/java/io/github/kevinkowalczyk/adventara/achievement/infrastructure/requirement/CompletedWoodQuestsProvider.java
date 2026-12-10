package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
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
 * Counts distinct completed quests with a wood progress objective.
 *
 * <p>{@link QuestStatusQuery} supplies completed IDs; {@link QuestCatalogQuery} identifies
 * definitions containing a {@link BlockTagObjective} for the {@code minecraft:logs} tag.
 * Only {@code AchievementTarget.All} is supported, and each matching quest ID contributes
 * one unit even when it contains multiple wood objectives. Progress is derived from existing
 * quest data, without a separate persisted achievement counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedWoodQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusQuery questStatuses;
    private final QuestCatalogQuery questCatalog;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.WOOD_QUEST_COMPLETED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        return getDistinctIdentities(playerId, key).orElseThrow().size();
    }

    @Override
    public Optional<Set<String>> getDistinctIdentities(
            UUID playerId, AchievementProgressKey key) {
        Set<String> completedQuestIds = questStatuses.keysWithStatus(
                playerId, QuestStatus.COMPLETED).stream()
                .filter(this::requiresWood)
                .map(QuestId::value)
                .collect(Collectors.toSet());
        return Optional.of(completedQuestIds);
    }

    private boolean requiresWood(QuestId questId) {
        return questCatalog.getQuest(questId)
                .filter(QuestAchievementTraits::requiresWood)
                .isPresent();
    }
}
