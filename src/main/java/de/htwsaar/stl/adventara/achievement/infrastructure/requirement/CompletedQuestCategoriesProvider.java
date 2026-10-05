package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedQuestCategoriesProvider implements AchievementRequirementProvider {
    private final QuestStatusService statuses;
    private final QuestService quests;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.QUEST_CATEGORY_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return getDistinctIdentities(player, requirement).orElseThrow().size();
    }
    @Override public Optional<Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        QuestType category = QuestType.valueOf(requirement.getTarget());
        return Optional.of(statuses.getQuestsWithStatus(player, QuestStatus.COMPLETED).stream()
                .filter(id -> { var quest = quests.getQuest(id); return quest != null && quest.getQuestType() == category; })
                .collect(Collectors.toSet()));
    }
}
