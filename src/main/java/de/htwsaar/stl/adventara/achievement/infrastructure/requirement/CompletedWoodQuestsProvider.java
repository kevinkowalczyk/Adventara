package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;

/** Distinct canonical identities; observed load-time facts are merged without double counting. */
@Component
@RequiredArgsConstructor
public class CompletedWoodQuestsProvider implements AchievementRequirementProvider {
    private final QuestStatusService questStatusService;
    private final QuestService questService;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.WOOD_QUEST_COMPLETED; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return getDistinctIdentities(player, requirement).orElseThrow().size();
    }
    @Override public Optional<Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        return java.util.Optional.of(questStatusService.getQuestsWithStatus(player, QuestStatus.COMPLETED).stream()
                .filter(id -> {
                    var quest = questService.getQuest(id);
                    return quest != null && quest.getObjectives().stream().anyMatch(objective ->
                            objective instanceof ProgressObjective progress && progress.target() == QuestTargetType.WOOD);
                }).collect(java.util.stream.Collectors.toSet()));
    }
}
