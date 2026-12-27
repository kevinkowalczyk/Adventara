package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.UUID;

/**
 * Applies gameplay facts to tracked quests. Each call updates matching objectives at most once,
 * marks changed players dirty and publishes progress, milestone and readiness events synchronously
 * on the calling thread. Untracked quests and unknown definitions are ignored.
 */
public interface QuestProgressRecorder {

    /**
     * @param player player credited with the block break
     * @param source immutable identity and tag membership captured before removal
     */
    void onBlockBreak(UUID player, BlockSource source);

    /**
     * @param player player credited with the kill
     * @param source immutable enemy identity captured at death
     * @param deathPosition enemy world and horizontal position at death
     */
    void onEntityKill(UUID player, EnemyKey source, WorldPosition deathPosition);

    /**
     * @param player player who discovered the structure
     * @param structure discovered platform-independent structure type
     */
    void onStructureDiscovery(UUID player, StructureType structure);

    /**
     * @param player player who completed the encounter
     * @param encounterId identifier of the encounter that finished with {@code COMPLETED}
     */
    void onEncounterCompleted(UUID player, EncounterId encounterId);

    /**
     * @param player player who arrived at the position
     * @param position reached world and horizontal coordinates
     */
    void onLocationVisit(UUID player, WorldPosition position);

    /**
     * Counts one conversation for {@code TALK_TO_NPC} objectives of quests that are active right now.
     * Callers must report it when the conversation opens, before the player can accept a quest in it.
     *
     * @param player player who talks to the NPC
     * @param npcId NPC the player talks to
     */
    void onNpcTalk(UUID player, NpcId npcId);

    /**
     * Adds handed-in items to one objective, capped at its required amount.
     *
     * @param amount positive increment; non-positive amounts are ignored
     */
    void addDeliveryProgress(UUID player, QuestId questId, ObjectiveKey objectiveKey, int amount);

    /**
     * Adds crafted items to matching objectives of active quests, capped at their required amounts.
     *
     * @param player player who crafted the items
     * @param item crafted item key
     * @param amount positive quantity taken; non-positive amounts are ignored
     */
    void onItemCraft(UUID player, ItemKey item, int amount);
}
