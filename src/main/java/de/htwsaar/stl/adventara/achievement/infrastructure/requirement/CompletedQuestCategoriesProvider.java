package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedQuestCategoriesProvider implements AchievementRequirementProvider {
    private final QuestStatusService statuses;
    private final QuestService quests;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.QUEST_CATEGORY_COMPLETED;
    }

    @Override
    public int getProgress(UUID playerId, AchievementRequirement requirement) {
        return getDistinctIdentities(playerId, requirement).orElseThrow().size();
    }

    @Override
    public Optional<Set<String>> getDistinctIdentities(
            UUID playerId, AchievementRequirement requirement) {
        QuestType category = ((AchievementTarget.QuestCategory) requirement.getTarget()).value();
        Set<String> completedQuestIds = statuses.getQuestsWithStatus(
                playerId, QuestStatus.COMPLETED).stream()
                .filter(questId -> {
                    var quest = quests.getQuest(questId);
                    return quest != null && quest.getQuestType() == category;
                })
                .collect(Collectors.toSet());
        return Optional.of(completedQuestIds);
    }
}
