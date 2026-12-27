package io.github.kevinkowalczyk.adventara.quest.domain.log;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.NpcTalkTarget;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.MilestonePolicy;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * The quest statuses, objective progress and reward claims of one player, with their lifecycle rules.
 *
 * <p>Lifecycle: {@code LOCKED -> UNLOCKED -> ACTIVE -> READY -> COMPLETED}, one step at a time, with
 * no backward moves. Each transition method returns {@code false} when the quest is unknown or not in
 * the expected status; then nothing changes and no event is recorded. A successful transition records
 * a {@link QuestStatusUpdatedEvent} followed by its specific event, if it has one, in pending order.
 * The caller pulls the pending events with {@link #pullEvents()} and publishes them.</p>
 *
 * <p>Progress exists for a quest exactly while it is {@code ACTIVE}. Activation creates zeroed progress
 * for every objective. When the last objective of an active quest is done, the quest moves to
 * {@code READY} in the same call and its progress is dropped. Completion creates one {@link RewardClaim}
 * per reward, which stays in the log until the reward was delivered. Recording methods take the quest
 * definitions they need as parameters; the log itself knows no catalog, campaign scope or requirement.
 * Every method is synchronized, so the log can be shared by the cache and the services. Live
 * {@link QuestProgress} trackers never leave the log: queries return copies.</p>
 */
public final class QuestLog {

    private final UUID player;
    private final Map<QuestId, QuestStatus> statuses;
    private final Map<QuestId, QuestProgress> progress;
    private final Map<UUID, RewardClaim> rewardClaims = new LinkedHashMap<>();
    /** Claims in delivery whose reward is being handed out right now; the others still wait for that. */
    private final Set<UUID> handOuts = new HashSet<>();
    private final List<DomainEvent> pendingEvents = new ArrayList<>();

    private QuestLog(
            UUID player,
            Map<QuestId, QuestStatus> statuses,
            Map<QuestId, QuestProgress> progress,
            List<RewardClaim> rewardClaims
    ) {
        this.player = Objects.requireNonNull(player, "player");
        this.statuses = new HashMap<>(statuses);
        this.progress = new HashMap<>(progress);
        rewardClaims.forEach(claim -> this.rewardClaims.put(claim.id(), claim));
    }

    /** @return a log without any quest status, progress or reward claim */
    public static QuestLog empty(UUID player) {
        return new QuestLog(player, Map.of(), Map.of(), List.of());
    }

    /**
     * Rebuilds a log from persisted data, without pending events. Progress of quests that are not
     * active is dropped. An active quest without stored progress starts with empty progress. A claim
     * stored as {@code DELIVERING} becomes {@code UNCERTAIN}: its delivery was interrupted, so the
     * player may already have the reward.
     *
     * @param statuses persisted statuses of the player
     * @param progress persisted progress of the player; its trackers are copied
     * @param rewardClaims persisted reward claims of the player
     */
    public static QuestLog restore(
            PlayerQuestStatuses statuses,
            PlayerQuestProgress progress,
            List<RewardClaim> rewardClaims
    ) {
        Objects.requireNonNull(statuses, "statuses");
        Objects.requireNonNull(progress, "progress");
        if (!statuses.player().equals(progress.player())) {
            throw new IllegalArgumentException("statuses and progress belong to different players");
        }

        Map<QuestId, QuestProgress> restored = new HashMap<>();
        statuses.statuses().forEach((questId, status) -> {
            if (status == QuestStatus.ACTIVE) {
                restored.put(questId, progress.find(questId)
                        .map(QuestProgress::copy)
                        .orElseGet(QuestLog::emptyProgress));
            }
        });
        List<RewardClaim> claims = rewardClaims.stream()
                .map(claim -> claim.state() == RewardClaimState.DELIVERING
                        ? claim.withState(RewardClaimState.UNCERTAIN)
                        : claim)
                .toList();
        return new QuestLog(statuses.player(), statuses.statuses(), restored, claims);
    }

    public UUID player() {
        return player;
    }

    /** @return the status of the quest, empty when the player has no status for it */
    public synchronized Optional<QuestStatus> statusOf(QuestId questId) {
        return Optional.ofNullable(statuses.get(Objects.requireNonNull(questId, "questId")));
    }

    /** @return the quests currently holding the given status */
    public synchronized Set<QuestId> questsWithStatus(QuestStatus status) {
        Objects.requireNonNull(status, "status");
        return statuses.entrySet().stream()
                .filter(entry -> entry.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Target of a player interaction with a quest (journal click or NPC turn-in). Players can only
     * accept unlocked quests and hand in ready quests; other statuses ignore the interaction.
     *
     * @return {@code ACTIVE} for unlocked, {@code COMPLETED} for ready quests, otherwise empty
     */
    public synchronized Optional<QuestStatus> interactionTarget(QuestId questId) {
        return statusOf(questId).flatMap(status -> switch (status) {
            case UNLOCKED -> Optional.of(QuestStatus.ACTIVE);
            case READY -> Optional.of(QuestStatus.COMPLETED);
            case LOCKED, ACTIVE, COMPLETED -> Optional.empty();
        });
    }

    /**
     * Outcome of accepting a quest through dialogue. Locked and unlocked quests are both accepted;
     * the caller checks the requirements of a locked quest, which the log does not know.
     */
    public synchronized AcceptanceResult acceptance(QuestId questId) {
        return statusOf(questId).map(status -> switch (status) {
            case LOCKED, UNLOCKED -> AcceptanceResult.ACCEPTED;
            case ACTIVE -> AcceptanceResult.ALREADY_ACTIVE;
            case READY -> AcceptanceResult.ALREADY_READY;
            case COMPLETED -> AcceptanceResult.ALREADY_COMPLETED;
        }).orElse(AcceptanceResult.QUEST_NOT_FOUND);
    }

    /** LOCKED -> UNLOCKED. */
    public synchronized boolean unlock(QuestId questId) {
        if (!move(questId, QuestStatus.LOCKED, QuestStatus.UNLOCKED)) {
            return false;
        }
        pendingEvents.add(new QuestUnlockedEvent(player, questId));
        return true;
    }

    /** UNLOCKED -> ACTIVE. Creates zeroed progress for every objective of the quest before recording. */
    public synchronized boolean activate(Quest quest) {
        Objects.requireNonNull(quest, "quest");
        QuestId questId = quest.id();
        if (statuses.get(questId) != QuestStatus.UNLOCKED) {
            return false;
        }

        progress.put(questId, zeroedProgress(quest));
        statuses.put(questId, QuestStatus.ACTIVE);
        pendingEvents.add(new QuestStatusUpdatedEvent(player, questId, QuestStatus.ACTIVE));
        pendingEvents.add(new QuestActivatedEvent(player, questId));
        return true;
    }

    /**
     * READY -> COMPLETED. Creates an open claim for every reward of the quest, in their order.
     *
     * @param completedAt the creation time of the claims
     */
    public synchronized boolean complete(Quest quest, Instant completedAt) {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(completedAt, "completedAt");
        if (!move(quest.id(), QuestStatus.READY, QuestStatus.COMPLETED)) {
            return false;
        }
        quest.rewards().stream()
                .map(reward -> RewardClaim.open(quest, reward, completedAt))
                .forEach(claim -> rewardClaims.put(claim.id(), claim));
        pendingEvents.add(new QuestCompletedEvent(player, quest.id()));
        return true;
    }

    /** @return all undelivered reward claims, oldest first */
    public synchronized List<RewardClaim> rewardClaims() {
        return List.copyOf(rewardClaims.values());
    }

    /**
     * OPEN -> DELIVERING. Must succeed and be stored before the reward is handed out, so no claim is
     * delivered twice.
     */
    public synchronized boolean beginDelivery(UUID claimId) {
        return moveClaim(claimId, RewardClaimState.OPEN, RewardClaimState.DELIVERING);
    }

    /**
     * Starts handing out the reward of a claim in delivery. From now on {@link #reopenWaiting} leaves it alone.
     *
     * @return {@code false} when the claim is not in delivery (any more) or its hand-out already started;
     *         then nothing may be handed out
     */
    public synchronized boolean beginHandOut(UUID claimId) {
        return isDelivering(claimId) && handOuts.add(claimId);
    }

    /**
     * Reopens every claim in delivery whose hand-out has not started, because the session ends first.
     *
     * @return whether any claim was reopened
     */
    public synchronized boolean reopenWaiting() {
        boolean reopened = false;
        for (RewardClaim claim : rewardClaims()) {
            if (!handOuts.contains(claim.id())) {
                reopened |= reopen(claim.id());
            }
        }
        return reopened;
    }

    /** Removes a claim in delivery, because the player received the reward. */
    public synchronized boolean delivered(UUID claimId) {
        if (!isDelivering(claimId)) {
            return false;
        }
        rewardClaims.remove(claimId);
        handOuts.remove(claimId);
        return true;
    }

    /** DELIVERING -> OPEN, for a delivery that certainly had no effect. */
    public synchronized boolean reopen(UUID claimId) {
        return moveClaim(claimId, RewardClaimState.DELIVERING, RewardClaimState.OPEN);
    }

    /** DELIVERING -> UNCERTAIN, for a delivery that may have had an effect. */
    public synchronized boolean markUncertain(UUID claimId) {
        return moveClaim(claimId, RewardClaimState.DELIVERING, RewardClaimState.UNCERTAIN);
    }

    /**
     * Adds the quests the log has no status for, as {@code LOCKED}. Records no events, because
     * initialisation is not a lifecycle change.
     *
     * @return the quests that were added, in the order given
     */
    public synchronized List<QuestId> addMissing(Collection<QuestId> questIds) {
        List<QuestId> added = new ArrayList<>();
        for (QuestId questId : questIds) {
            Objects.requireNonNull(questId, "questId");
            if (!statuses.containsKey(questId)) {
                statuses.put(questId, QuestStatus.LOCKED);
                added.add(questId);
            }
        }
        return List.copyOf(added);
    }

    /**
     * Sets any status, bypassing the lifecycle rules. Used by administrators. Progress follows the
     * status: an active quest gets fresh zeroed progress that replaces any existing progress, and any
     * other status drops the progress. Existing reward claims stay, and completing a quest this way creates
     * none. Records only {@link QuestStatusUpdatedEvent}, even when the
     * status does not change.
     */
    public synchronized void overrideStatus(Quest quest, QuestStatus status) {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(status, "status");
        QuestId questId = quest.id();
        statuses.put(questId, status);
        if (status == QuestStatus.ACTIVE) {
            progress.put(questId, zeroedProgress(quest));
        } else {
            progress.remove(questId);
        }
        pendingEvents.add(new QuestStatusUpdatedEvent(player, questId, status));
    }

    /**
     * Counts one block break for every given quest that is active in this log. Each matching objective
     * advances at most once.
     *
     * @param quests definitions of the quests that may take progress; quests that are not active are ignored
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean recordBlockBreak(BlockSource source, Collection<Quest> quests) {
        Objects.requireNonNull(source, "source");
        return advanceActive(quests, (quest, tracker) -> tracker.registerBlockBreak(source, quest.objectives()));
    }

    /**
     * Counts one enemy kill for every given quest that is active in this log.
     *
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean recordEntityKill(
            EnemyKey source, WorldPosition deathPosition, Collection<Quest> quests
    ) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(deathPosition, "deathPosition");
        return advanceActive(quests, (quest, tracker) ->
                tracker.registerEntityKill(source, quest.objectives(), deathPosition));
    }

    /**
     * Counts one discovery of a structure type for every given quest that is active in this log.
     *
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean recordStructureDiscovery(StructureType structure, Collection<Quest> quests) {
        Objects.requireNonNull(structure, "structure");
        return advanceActive(quests, (quest, tracker) ->
                tracker.registerStructureDiscovery(structure, quest.objectives()));
    }

    /**
     * Counts one completed encounter for every given quest that is active in this log.
     *
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean recordEncounterCompletion(EncounterId encounterId, Collection<Quest> quests) {
        Objects.requireNonNull(encounterId, "encounterId");
        return advanceActive(quests, (quest, tracker) ->
                tracker.registerEncounterCompletion(encounterId, quest.objectives()));
    }

    /**
     * Counts one arrival at a position for every given quest that is active in this log.
     *
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean recordLocationVisit(WorldPosition position, Collection<Quest> quests) {
        Objects.requireNonNull(position, "position");
        return advanceActive(quests, (quest, tracker) ->
                tracker.registerLocationVisit(position, quest.objectives()));
    }

    /**
     * Counts crafted items for every given quest that is active in this log, capped at each matching
     * objective's required amount. Non-positive amounts are ignored.
     *
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean recordItemCraft(ItemKey item, int amount, Collection<Quest> quests) {
        Objects.requireNonNull(item, "item");
        if (amount <= 0) {
            return false;
        }
        return advanceActive(quests, (quest, tracker) -> tracker.registerItemCraft(item, amount, quest.objectives()));
    }

    /**
     * Counts one conversation with an NPC for the {@code TALK_TO_NPC} objectives captured before the
     * interaction opened. Quests that are not active and objectives absent from {@code captured} are ignored.
     *
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean recordNpcTalk(
            NpcId npcId, Collection<NpcTalkTarget> captured, Collection<Quest> quests
    ) {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(captured, "captured");
        if (captured.isEmpty()) {
            return false;
        }
        Map<QuestId, Set<ObjectiveKey>> allowedByQuest = new HashMap<>();
        for (NpcTalkTarget target : captured) {
            Objects.requireNonNull(target, "target");
            allowedByQuest.computeIfAbsent(target.questId(), ignored -> new HashSet<>())
                    .add(target.objectiveKey());
        }
        return advanceActive(quests, (quest, tracker) -> {
            Set<ObjectiveKey> allowedKeys = allowedByQuest.get(quest.id());
            return allowedKeys != null && tracker.registerNpcTalk(npcId, allowedKeys, quest.objectives());
        });
    }

    /**
     * Adds handed-in items to one objective of an active quest, capped at its required amount. Unknown
     * objective keys, non-positive amounts and quests that are not active are ignored.
     *
     * @return {@code true} when progress, a milestone or a status changed
     */
    public synchronized boolean addDeliveryProgress(Quest quest, ObjectiveKey objectiveKey, int amount) {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(objectiveKey, "objectiveKey");
        if (amount <= 0) {
            return false;
        }

        Optional<Objective> objective = quest.objectives().stream()
                .filter(candidate -> candidate.getKey().equals(objectiveKey))
                .findFirst();
        if (objective.isEmpty()) {
            return false;
        }

        return advanceActive(List.of(quest), (ignored, tracker) -> tracker.increaseProgress(objective.get(), amount));
    }

    /** @return the objective counts of one active quest, empty when the quest is not active */
    public synchronized Map<ObjectiveKey, Integer> progressOf(QuestId questId) {
        QuestProgress tracker = progress.get(Objects.requireNonNull(questId, "questId"));
        return tracker == null ? Map.of() : tracker.asMap();
    }

    /** @return the current count of one objective, zero when the quest is not active */
    public synchronized int amountOf(QuestId questId, ObjectiveKey objectiveKey) {
        QuestProgress tracker = progress.get(Objects.requireNonNull(questId, "questId"));
        return tracker == null ? 0 : tracker.getProgress(Objects.requireNonNull(objectiveKey, "objectiveKey"));
    }

    /** @return an immutable copy of the progress of all active quests */
    public synchronized PlayerQuestProgress progressSnapshot() {
        Map<QuestId, QuestProgress> copies = new HashMap<>();
        progress.forEach((questId, tracker) -> copies.put(questId, tracker.copy()));
        return new PlayerQuestProgress(player, copies);
    }

    /** @return the events recorded since the last call, in order, and clears them from the log */
    public synchronized List<DomainEvent> pullEvents() {
        List<DomainEvent> events = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return events;
    }

    /** @return an immutable copy of all statuses of the player */
    public synchronized PlayerQuestStatuses snapshot() {
        return new PlayerQuestStatuses(player, statuses);
    }

    /** @return statuses, progress and reward claims of the player taken together, for persistence */
    public synchronized QuestLogSnapshot persistenceSnapshot() {
        return new QuestLogSnapshot(snapshot(), progressSnapshot(), rewardClaims());
    }

    /** Moves one quest from {@code from} to {@code to} and records the status update. */
    private boolean move(QuestId questId, QuestStatus from, QuestStatus to) {
        Objects.requireNonNull(questId, "questId");
        if (statuses.get(questId) != from) {
            return false;
        }
        statuses.put(questId, to);
        pendingEvents.add(new QuestStatusUpdatedEvent(player, questId, to));
        return true;
    }

    private boolean moveClaim(UUID claimId, RewardClaimState from, RewardClaimState to) {
        RewardClaim claim = rewardClaims.get(Objects.requireNonNull(claimId, "claimId"));
        if (claim == null || claim.state() != from) {
            return false;
        }
        rewardClaims.put(claimId, claim.withState(to));
        handOuts.remove(claimId);
        return true;
    }

    private boolean isDelivering(UUID claimId) {
        RewardClaim claim = rewardClaims.get(Objects.requireNonNull(claimId, "claimId"));
        return claim != null && claim.state() == RewardClaimState.DELIVERING;
    }

    /** Applies one update to every given quest that is active here; other quests are ignored. */
    private boolean advanceActive(Collection<Quest> quests, BiPredicate<Quest, QuestProgress> update) {
        boolean changed = false;
        for (Quest quest : quests) {
            if (statuses.get(quest.id()) == QuestStatus.ACTIVE) {
                QuestProgress tracker = progress.computeIfAbsent(quest.id(), ignored -> zeroedProgress(quest));
                changed |= advanceQuest(quest, tracker, update);
            }
        }
        return changed;
    }

    /**
     * Applies one update to an active quest, then records its milestones, its progress change and, when
     * it just became complete, its readiness. The order of the events is milestones, progress update,
     * status update to {@code READY}, then the readiness event.
     */
    private boolean advanceQuest(Quest quest, QuestProgress tracker, BiPredicate<Quest, QuestProgress> update) {
        boolean wasCompleted = tracker.isCompleted(quest.objectives());
        boolean changed = update.test(quest, tracker);
        boolean isCompleted = tracker.isCompleted(quest.objectives());

        boolean milestoneChanged = recordNewMilestones(quest, tracker);

        if (changed) {
            pendingEvents.add(new ProgressUpdatedEvent(player, quest.id()));
        }
        if (!wasCompleted && isCompleted) {
            becomeReady(quest.id());
        }
        return changed || milestoneChanged;
    }

    /** Records each milestone reached for the first time and returns whether any was new. */
    private boolean recordNewMilestones(Quest quest, QuestProgress tracker) {
        boolean changed = false;
        for (Objective objective : quest.objectives()) {
            ObjectiveKey key = objective.getKey();
            int currentProgress = tracker.getProgress(key);
            int requiredProgress = objective.getAmount();

            Optional<QuestProgressMileStone> milestone = MilestonePolicy.reached(currentProgress, requiredProgress);
            if (milestone.isEmpty() || tracker.hasReachedMilestone(key, milestone.get())) {
                continue;
            }

            tracker.updateMilestone(key, milestone.get());
            changed = true;
            pendingEvents.add(new ObjectiveProgressMilestoneEvent(
                    player, quest.id(), key, currentProgress, requiredProgress, milestone.get()));
        }
        return changed;
    }

    /** ACTIVE -> READY, dropping the progress, which only lives while the quest is active. */
    private void becomeReady(QuestId questId) {
        statuses.put(questId, QuestStatus.READY);
        progress.remove(questId);
        pendingEvents.add(new QuestStatusUpdatedEvent(player, questId, QuestStatus.READY));
        pendingEvents.add(new QuestReadyEvent(player, questId));
    }

    private static QuestProgress zeroedProgress(Quest quest) {
        Map<ObjectiveKey, Integer> counts = new HashMap<>();
        Map<ObjectiveKey, QuestProgressMileStone> milestones = new HashMap<>();
        for (Objective objective : quest.objectives()) {
            counts.put(objective.getKey(), 0);
            milestones.put(objective.getKey(), QuestProgressMileStone.NONE);
        }
        return new QuestProgress(counts, milestones);
    }

    private static QuestProgress emptyProgress() {
        return new QuestProgress(new HashMap<>(), new HashMap<>());
    }
}
