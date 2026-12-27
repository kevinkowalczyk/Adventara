package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.NpcTalkTarget;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Collection;
import java.util.List;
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
     * Captures the currently active, unfinished {@code TALK_TO_NPC} objectives targeting the given NPC
     * before a dialogue or fallback quest menu opens.
     *
     * @param player player interacting with the NPC
     * @param npcId NPC being interacted with
     * @return immutable snapshot of eligible targets at capture time
     */
    List<NpcTalkTarget> captureNpcTalkTargets(UUID player, NpcId npcId);

    /**
     * Records a completed opening of an NPC dialogue or fallback quest menu against the objectives
     * captured before dispatch. Quests accepted during that interaction are absent from
     * {@code capturedTargets} and therefore cannot be credited by it.
     *
     * @param player player who opened the dialogue or fallback quest menu
     * @param npcId NPC interacted with
     * @param capturedTargets snapshot obtained via {@link #captureNpcTalkTargets(UUID, NpcId)}
     */
    void onNpcTalk(UUID player, NpcId npcId, Collection<NpcTalkTarget> capturedTargets);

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
