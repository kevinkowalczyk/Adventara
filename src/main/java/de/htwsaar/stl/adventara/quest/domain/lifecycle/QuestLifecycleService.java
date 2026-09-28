package de.htwsaar.stl.adventara.quest.domain.lifecycle;

import de.htwsaar.stl.adventara.dialogue.domain.AcceptanceResult;

import java.util.Collection;
import java.util.UUID;

public interface QuestLifecycleService {

    /**
     * Activates an unlocked quest for a player.
     * <p>
     * UNLOCKED -> ACTIVE
     *
     * @param player the player
     * @param questKey the name of the quest
     */
    void activateQuest(UUID player, String questKey);

    AcceptanceResult acceptQuestFromDialogue(UUID player, String questKey);

                                             /**
     * Marks an active quest as ready for submission after all objectives
     * have been completed.
     * <p>
     * ACTIVE -> READY
     *
     * @param player the player
     * @param questKey the name of the quest
     */
    void readyQuest(UUID player, String questKey);

    /**
     * Completes a quest after the player submits a quest that is ready.
     * <p>
     * READY -> COMPLETED
     *
     * @param player the player
     * @param questKey the name of the quest
     */
    void completeQuest(UUID player, String questKey);

    /**
     * Checks locked quests and unlocks those whose requirements are fulfilled
     * by the player's current state. Dialogue quests require explicit unlocking.
     * <p>
     * LOCKED -> UNLOCKED
     *
     * @param player the player
     */
    void unlockQuests(UUID player);

    /**
     * Unlocks the quest for the specified player
     * <p>
     * LOCKED -> UNLOCKED
     *
     * @param player the player
     * @param questKey quest that may be unlocked
     */
    void unlockQuest(UUID player, String questKey);

    /**
     * Checks only the supplied quests and unlocks eligible locked quests.
     * Dialogue quests are excluded from automatic unlocking.
     * This is used when a campaign becomes active so quests of other campaigns
     * remain untouched.
     *
     * @param player the player
     * @param questKeys quests that may be unlocked
     */
    void unlockQuests(UUID player, Collection<String> questKeys);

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
