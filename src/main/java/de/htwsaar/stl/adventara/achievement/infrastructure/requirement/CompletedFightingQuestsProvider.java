package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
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
 * Counts distinct completed fighting quest IDs from {@link QuestStatusService}.
 *
 * <p>Only {@code AchievementTarget.All} is supported. {@link QuestCatalogQuery} identifies quests
 * classified as {@link QuestType#FIGHTING}; each matching completed ID contributes one unit.
 * Progress is derived from quest statuses and definitions rather than a persisted achievement
 * counter. This preserves the original fighting-quest requirement's meaning.
 */
@Component
@RequiredArgsConstructor
public class CompletedFightingQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusService questStatusService;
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
        Set<String> completedQuestIds = questStatusService.getQuestsWithStatus(
                playerId, QuestStatus.COMPLETED).stream()
                .filter(questId -> questCatalog.getQuest(questId)
                        .filter(quest -> quest.getQuestType() == QuestType.FIGHTING)
                        .isPresent())
                .collect(Collectors.toSet());
        return Optional.of(completedQuestIds);
    }
}
