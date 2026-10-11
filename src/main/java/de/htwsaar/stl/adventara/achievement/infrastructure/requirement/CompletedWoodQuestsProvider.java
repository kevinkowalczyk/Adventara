package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Counts distinct completed quests with a wood progress objective.
 *
 * <p>{@link QuestStatusService} supplies completed IDs; {@link QuestService} identifies
 * definitions containing a {@link BlockTagObjective} for the {@code minecraft:logs} tag.
 * Only {@code AchievementTarget.All} is supported, and each matching quest ID contributes
 * one unit even when it contains multiple wood objectives. Progress is derived from existing
 * quest data, without a separate persisted achievement counter.
 */
@Component
@RequiredArgsConstructor
public class CompletedWoodQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusService questStatusService;
    private final QuestService questService;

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
        Set<String> completedQuestIds = questStatusService.getQuestsWithStatus(
                playerId, QuestStatus.COMPLETED).stream()
                .filter(this::requiresWood)
                .collect(Collectors.toSet());
        return Optional.of(completedQuestIds);
    }

    /** Wood quests explicitly require the shared logs tag; exact blocks remain distinct targets. */
    private boolean requiresWood(String questId) {
        var quest = questService.getQuest(questId);
        return quest != null && quest.getObjectives().stream().anyMatch(objective ->
                objective instanceof BlockTagObjective blocks
                        && blocks.tag().equals(new BlockTagKey("minecraft:logs")));
    }
}
