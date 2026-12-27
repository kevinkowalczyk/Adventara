package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.NpcTalkTarget;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Applies gameplay facts to the objective progress held by each player's {@link QuestLog}. The log
 * decides which active quests move and when they become ready; this service supplies the quest
 * definitions, marks changed players dirty and publishes the events the log recorded, in order.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestProgressService implements QuestProgressQuery, QuestProgressRecorder {

    private final QuestLogRepository questLogs;
    private final QuestCatalogQuery catalog;
    private final DomainEventPublisher eventPublisher;

    @Override
    public int currentProgress(UUID player, QuestId questId, ObjectiveKey objectiveKey) {
        return questLogs.find(player)
                .map(log -> log.amountOf(questId, objectiveKey))
                .orElse(0);
    }

    @Override
    public Map<ObjectiveKey, Integer> progressOf(UUID player, QuestId questId) {
        return questLogs.find(player)
                .map(log -> log.progressOf(questId))
                .orElse(Map.of());
    }

    @Override
    public PlayerQuestProgress allProgressOf(UUID player) {
        return questLogs.find(player)
                .map(QuestLog::progressSnapshot)
                .orElseGet(() -> PlayerQuestProgress.empty(player));
    }

    @Override
    public void addDeliveryProgress(UUID player, QuestId questId, ObjectiveKey objectiveKey, int amount) {
        questLogs.find(player).ifPresent(log -> catalog.getQuest(questId).ifPresent(quest ->
                commit(log, log.addDeliveryProgress(quest, objectiveKey, amount))));
    }

    @Override
    public void onBlockBreak(UUID player, BlockSource source) {
        Objects.requireNonNull(source, "source");
        recordOnActiveQuests(player, (log, quests) -> log.recordBlockBreak(source, quests));
    }

    @Override
    public void onEntityKill(UUID player, EnemyKey source, WorldPosition deathPosition) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(deathPosition, "deathPosition");
        recordOnActiveQuests(player, (log, quests) -> log.recordEntityKill(source, deathPosition, quests));
    }

    @Override
    public void onStructureDiscovery(UUID player, StructureType structure) {
        Objects.requireNonNull(structure, "structure");
        recordOnActiveQuests(player, (log, quests) -> log.recordStructureDiscovery(structure, quests));
    }

    @Override
    public void onEncounterCompleted(UUID player, EncounterId encounterId) {
        Objects.requireNonNull(encounterId, "encounterId");
        recordOnActiveQuests(player, (log, quests) -> log.recordEncounterCompletion(encounterId, quests));
    }

    @Override
    public void onLocationVisit(UUID player, WorldPosition position) {
        Objects.requireNonNull(position, "position");
        recordOnActiveQuests(player, (log, quests) -> log.recordLocationVisit(position, quests));
    }

    @Override
    public void onItemCraft(UUID player, ItemKey item, int amount) {
        Objects.requireNonNull(item, "item");
        if (amount <= 0) {
            return;
        }
        recordOnActiveQuests(player, (log, quests) -> log.recordItemCraft(item, amount, quests));
    }

    @Override
    public List<NpcTalkTarget> captureNpcTalkTargets(UUID player, NpcId npcId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(npcId, "npcId");
        return questLogs.find(player)
                .map(questLog -> findOpenTalkTargets(questLog, npcId))
                .orElseGet(List::of);
    }

    @Override
    public void onNpcTalk(UUID player, NpcId npcId, Collection<NpcTalkTarget> capturedTargets) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(capturedTargets, "capturedTargets");
        if (capturedTargets.isEmpty()) {
            return;
        }
        recordOnActiveQuests(player, (log, quests) -> log.recordNpcTalk(npcId, capturedTargets, quests));
    }

    private List<NpcTalkTarget> findOpenTalkTargets(QuestLog questLog, NpcId npcId) {
        List<NpcTalkTarget> targets = new ArrayList<>();
        for (Quest quest : activeDefinitions(questLog)) {
            for (Objective objective : quest.objectives()) {
                if (objective instanceof TalkToNpcObjective talk
                        && talk.npcId().equals(npcId)
                        && questLog.amountOf(quest.id(), talk.key()) < talk.getAmount()) {
                    targets.add(new NpcTalkTarget(quest.id(), talk.key()));
                }
            }
        }
        return List.copyOf(targets);
    }

    /** Hands the definitions of the log's active quests to one recording call, then commits it. */
    private void recordOnActiveQuests(UUID player, ProgressRecording recording) {
        questLogs.find(player).ifPresent(log -> commit(log, recording.record(log, activeDefinitions(log))));
    }

    /**
     * Definitions of the quests active in the log. A quest whose definition no longer exists is logged
     * and skipped.
     */
    private List<Quest> activeDefinitions(QuestLog questLog) {
        List<Quest> quests = new ArrayList<>();
        for (QuestId questId : questLog.questsWithStatus(QuestStatus.ACTIVE)) {
            Optional<Quest> quest = catalog.getQuest(questId);
            if (quest.isPresent()) {
                quests.add(quest.get());
            } else {
                log.warn(
                        "Skipping progress for player {} because quest definition '{}' no longer exists",
                        questLog.player(),
                        questId
                );
            }
        }
        return quests;
    }

    /** Marks the player dirty when the log changed, then publishes the recorded events in order. */
    private void commit(QuestLog log, boolean changed) {
        if (changed) {
            questLogs.changed(log);
        }
        log.pullEvents().forEach(eventPublisher::publish);
    }

    /** One gameplay input recorded on a player's quest log. */
    @FunctionalInterface
    private interface ProgressRecording {

        /**
         * @param activeQuests definitions of the quests that are active in the log
         * @return {@code true} when progress, a milestone or a status changed
         */
        boolean record(QuestLog log, Collection<Quest> activeQuests);
    }
}
