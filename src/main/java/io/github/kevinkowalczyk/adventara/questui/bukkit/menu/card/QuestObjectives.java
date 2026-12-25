package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.function.Function;

/** Shared progress and requirement wording for cards and details. */
final class QuestObjectives {

    private QuestObjectives() {
    }

    /** Ready and completed quests count every objective as done, even after progress was dropped. */
    static int current(QuestView view, Objective objective) {
        if (view.status() == QuestStatus.READY || view.status() == QuestStatus.COMPLETED) {
            return objective.getAmount();
        }
        return Math.clamp(view.progress().getOrDefault(objective.getKey(), 0), 0, objective.getAmount());
    }

    static int currentTotal(QuestView view) {
        return view.quest().objectives().stream().mapToInt(objective -> current(view, objective)).sum();
    }

    static int requiredTotal(QuestView view) {
        return view.quest().objectives().stream().mapToInt(Objective::getAmount).sum();
    }

    static String requirementLabel(Requirement requirement, QuestView view, Function<QuestId, String> questNames) {
        return switch (requirement) {
            case CompletedQuestRequirement completed -> "Complete " + questNames.apply(completed.quest());
            case SkillLevelRequirement skill -> "Reach " + QuestMenuTexts.keyLabel(skill.skill().name())
                    + " level " + skill.level();
            case TalkToNpcRequirement talk -> QuestMenuTexts.TALK_TO
                    + view.npcDisplayNames().getOrDefault(talk.npcId(), talk.npcId().value());
        };
    }
}
