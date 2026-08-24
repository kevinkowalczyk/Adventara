package de.htwsaar.stl.questplugin.achievement.model;

import lombok.RequiredArgsConstructor;
import lombok.Getter;

@Getter
@RequiredArgsConstructor
public enum AchievementType {

    QUEST_HUNTER("Quest Hunter", "You completed 10 Quests",
            AchievementRank.GOLD),
    MONSTER_KILLER("Monster Killer", "You completed 5 fighting quests",
            AchievementRank.BRONZE),
    WOODCUTTING_MASTER("Woodcutting Master", "You completed 5 wood-related quests",
            AchievementRank.BEGINNER),
    MINING_MASTER("Mining Master", "You completed 5 stone-related quests",
            AchievementRank.BEGINNER );

    private final String title;
    private final String description;
    private final AchievementRank rank;
}
