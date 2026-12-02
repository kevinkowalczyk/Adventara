package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;

/**
 * Classifies quest definitions for the fighting and wood quest achievements. Providers and the
 * live progress listener share these rules so loaded and observed progress agree.
 */
public final class QuestAchievementTraits {
    private static final BlockTagKey LOGS = new BlockTagKey("minecraft:logs");

    private QuestAchievementTraits() {
    }

    /** @return whether the quest is classified as a fighting quest */
    public static boolean isFighting(Quest quest) {
        return quest.questType() == QuestType.FIGHTING;
    }

    /**
     * Wood quests explicitly require the shared logs tag; exact blocks remain distinct targets.
     *
     * @return whether any objective of the quest progresses on the {@code minecraft:logs} tag
     */
    public static boolean requiresWood(Quest quest) {
        return quest.objectives().stream().anyMatch(objective ->
                objective instanceof BlockTagObjective blocks && blocks.tag().equals(LOGS));
    }
}
