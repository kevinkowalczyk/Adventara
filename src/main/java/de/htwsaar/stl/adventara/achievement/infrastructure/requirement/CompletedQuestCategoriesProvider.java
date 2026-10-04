package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Distinct completed quests of a configured QuestType; derived from quest statuses. */
@Component
@RequiredArgsConstructor
public class CompletedQuestCategoriesProvider implements AchievementRequirementProvider {
    private final QuestStatusService statuses;
    private final QuestService quests;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.QUEST_CATEGORY_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        QuestType category = QuestType.valueOf(requirement.getTarget());
        return (int) statuses.getQuestsWithStatus(player, QuestStatus.COMPLETED).stream()
                .map(quests::getQuest).filter(java.util.Objects::nonNull)
                .filter(quest -> quest.getQuestType() == category).count();
    }
}
