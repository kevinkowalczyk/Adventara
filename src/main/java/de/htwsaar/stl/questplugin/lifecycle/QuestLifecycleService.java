package de.htwsaar.stl.questplugin.lifecycle;

import java.util.Collection;
import java.util.UUID;

public interface QuestLifecycleService {

    /**
     * Activates an unlocked quest for a player.
     * <p>
     * UNLOCKED -> ACTIVE
     *
     * @param player the player
     * @param questName the name of the quest
     */
    void activateQuest(UUID player, String questName);

    /**
     * Marks an active quest as ready for submission after all objectives
     * have been completed.
     * <p>
     * ACTIVE -> READY
     *
     * @param player the player
     * @param questName the name of the quest
     */
    void readyQuest(UUID player, String questName);

    /**
     * Completes a quest after the player submits a quest that is ready.
     * <p>
     * READY -> COMPLETED
     *
     * @param player the player
     * @param questName the name of the quest
     */
    void completeQuest(UUID player, String questName);

    /**
     * Checks all locked quests and unlocks those whose requirements
     * are fulfilled by the player's current state.
     * <p>
     * LOCKED -> UNLOCKED
     *
     * @param player the player
     */
    void unlockQuests(UUID player);

    /**
     * Checks only the supplied quests and unlocks eligible locked quests.
     * This is used when a campaign becomes active so quests of other campaigns
     * remain untouched.
     *
     * @param player the player
     * @param questNames quests that may be unlocked
     */
    void unlockQuests(UUID player, Collection<String> questNames);

    /**
     * Attempts to unlock a quest through an interaction with an NPC.
     * The quest is unlocked only if all of its requirements are fulfilled,
     * including the NPC interaction requirement.
     * <p>
     * LOCKED -> UNLOCKED
     *
     * @param player the player
     * @param questName the name of the quest
     * @param npcId the identifier of the NPC the player interacted with
     */
    void unlockQuestFromNpc(UUID player, String questName, String npcId);
}
