package io.github.kevinkowalczyk.adventara.quest.domain.model;

/**
 * Immutable reward granted when a quest is completed: either built in (money, skill XP) or an
 * item defined in {@code rewards.yml}.
 */
public sealed interface Reward permits BuiltInReward, ItemReward {

    /** @return how many units of the reward are granted */
    int amount();

    /** @return the name used in quest definitions and logs */
    String name();
}
