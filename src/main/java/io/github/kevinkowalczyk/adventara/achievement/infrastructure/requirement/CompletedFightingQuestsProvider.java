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
 * Counts distinct completed fighting quest IDs from {@link QuestStatusQuery}.
 *
 * <p>Only {@code AchievementTarget.All} is supported. {@link QuestCatalogQuery} identifies quests
 * classified as fighting by {@link QuestAchievementTraits#isFighting}; each matching completed ID contributes one unit.
 * Progress is derived from quest statuses and definitions rather than a persisted achievement
 * counter. This preserves the original fighting-quest requirement's meaning.
 */
@Component
@RequiredArgsConstructor
public class CompletedFightingQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusQuery questStatuses;
    private final QuestCatalogQuery questCatalog;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.FIGHTING_QUEST_COMPLETED;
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
                .filter(questId -> questCatalog.getQuest(questId)
                        .filter(QuestAchievementTraits::isFighting)
                        .isPresent())
                .map(QuestId::value)
                .collect(Collectors.toSet());
        return Optional.of(completedQuestIds);
    }
}
