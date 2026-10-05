package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementUnlockedEvent;
import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementChange;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementEntry;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementPlayerState;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.AchievementRequirementService;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AchievementServiceImpl implements AchievementService {
    private final AchievementCache cache;
    private final AchievementRegistry registry;
    private final AchievementRequirementService requirements;
    private final Clock clock;
    private final PlayerDataCache playerData;
    private final EventBus events;

    @Override
    public Optional<PlayerAchievement> getPlayerAchievement(UUID playerId, String achievementId) {
        return cache.getPlayerAchievement(playerId, achievementId);
    }

    @Override
    public Collection<PlayerAchievement> getAllAchievements(UUID playerId) {
        return cache.getAllPlayerAchievements(playerId);
    }

    @Override
    public AchievementOverview overview(UUID playerId) {
        return cache.withPlayer(playerId, state -> {
            if (!state.ready()) {
                return new AchievementOverview(false, state.loadFailed(), List.of());
            }
            Map<AchievementStatisticKey, Integer> progress = new HashMap<>();
            List<AchievementEntry> entries = new ArrayList<>();
            for (String achievementId : registry.getIds()) {
                Achievement definition = requireDefinition(achievementId);
                var requirement = definition.getRequirement();
                int currentProgress = progress.computeIfAbsent(
                        statisticKey(requirement),
                        ignored -> sourceProgress(playerId, state, requirement));
                entries.add(new AchievementEntry(achievementId, definition, currentProgress,
                        prerequisitesMet(state, definition),
                        state.unlocks().get(achievementId)));
            }
            return new AchievementOverview(true, entries);
        });
    }

    @Override
    public boolean isReady(UUID playerId) {
        return cache.withPlayer(playerId, AchievementPlayerState::ready);
    }

    @Override
    public int getProgress(UUID playerId, String achievementId) {
        return cache.withPlayer(playerId,
                state -> sourceProgress(
                        playerId, state, requireDefinition(achievementId).getRequirement()));
    }

    @Override
    public boolean checkRequirementsForAchievement(UUID playerId, String achievementId) {
        return cache.withPlayer(playerId,
                state -> isUnlockable(playerId, state, requireDefinition(achievementId)));
    }

    private boolean isUnlockable(
            UUID playerId, AchievementPlayerState state, Achievement definition) {
        return state.ready()
                && prerequisitesMet(state, definition)
                && sourceProgress(playerId, state, definition.getRequirement())
                        >= definition.getRequirement().getAmount();
    }

    private static boolean prerequisitesMet(AchievementPlayerState state, Achievement definition) {
        return state.unlocks().keySet().containsAll(definition.getPrerequisites());
    }

    @Override
    public PlayerAchievement unlockAchievement(UUID playerId, String achievementId) {
        return cache.withPlayer(playerId, state -> {
            if (state.unlocks().containsKey(achievementId)) {
                return new PlayerAchievement(
                        playerId, achievementId, state.unlocks().get(achievementId));
            }
            if (!isUnlockable(playerId, state, requireDefinition(achievementId))) {
                throw new IllegalStateException("Achievement not unlockable: " + achievementId);
            }
            unlock(playerId, achievementId, state);
            evaluate(playerId, state, registry.dependentsOf(achievementId));
            return new PlayerAchievement(
                    playerId, achievementId, state.unlocks().get(achievementId));
        });
    }

    @Override
    public Optional<PlayerAchievement> tryUnlockAchievement(UUID playerId, String achievementId) {
        return cache.withPlayer(playerId, state -> {
            if (state.unlocks().containsKey(achievementId)) {
                return Optional.of(new PlayerAchievement(
                        playerId, achievementId, state.unlocks().get(achievementId)));
            }
            if (!isUnlockable(playerId, state, requireDefinition(achievementId))) {
                return Optional.empty();
            }
            unlock(playerId, achievementId, state);
            evaluate(playerId, state, registry.dependentsOf(achievementId));
            return Optional.of(new PlayerAchievement(
                    playerId, achievementId, state.unlocks().get(achievementId)));
        });
    }

    @Override
    public void completeLoad(UUID playerId) {
        cache.withPlayer(playerId, state -> {
            while (!state.pending().isEmpty()) {
                applyChange(playerId, state, state.pending().remove(), false);
            }
            state.setReady(true);
            state.setLoadFailed(false);
            evaluate(playerId, state, registry.getIds());
            return null;
        });
    }

    @Override
    public void requirementChanged(
            UUID playerId, AchievementRequirementType type, String target, boolean increment) {
        if (increment && !type.isActionStatistic()) {
            throw new IllegalArgumentException(
                    "Derived requirements cannot receive action increments: " + type);
        }
        cache.withPlayer(playerId, state -> {
            AchievementChange change = new AchievementChange(type, target, increment);
            if (!state.ready()) {
                state.pending().add(change);
            } else {
                applyChange(playerId, state, change, true);
            }
            return null;
        });
    }

    @Override
    public void observeSource(UUID playerId, AchievementRequirementType type, String target,
            String identity, int value) {
        cache.withPlayer(playerId, state -> {
            if (!state.ready()) {
                state.pending().add(new AchievementChange(type, target, false, identity, value));
            } else {
                applyChange(playerId, state, new AchievementChange(type, target, false), true);
            }
            return null;
        });
    }

    private int sourceProgress(
            UUID playerId, AchievementPlayerState state, AchievementRequirement requirement) {
        var observations = state.observations().getOrDefault(
                statisticKey(requirement),
                Map.of());
        int currentProgress = observations.isEmpty()
                ? requirements.getProgress(playerId, requirement)
                : requirements.getProgress(playerId, requirement, observations);
        return Math.max(0, currentProgress);
    }

    private void applyChange(UUID playerId, AchievementPlayerState state,
            AchievementChange change, boolean evaluateAchievements) {
        recordObservations(state, change);
        if (change.increment()) {
            incrementStatistics(state, change);
            playerData.markDirty(playerId);
        }
        if (evaluateAchievements) {
            evaluateChangedRequirement(playerId, state, change);
        }
    }

    private static void recordObservations(AchievementPlayerState state, AchievementChange change) {
        if (change.identity() == null) {
            return;
        }
        observe(state, new AchievementStatisticKey(change.type(), change.target()), change);
        if (!change.target().equals("*")) {
            observe(state, new AchievementStatisticKey(change.type(), "*"), change);
        }
    }

    private static void incrementStatistics(
            AchievementPlayerState state, AchievementChange change) {
        increment(state, new AchievementStatisticKey(change.type(), change.target()));
        if (!change.target().equals("*")) {
            increment(state, new AchievementStatisticKey(change.type(), "*"));
        }
    }

    private void evaluateChangedRequirement(UUID playerId, AchievementPlayerState state,
            AchievementChange change) {
        Collection<String> affectedAchievementIds = registry.forRequirement(
                change.type(), change.target());
        evaluate(playerId, state, affectedAchievementIds);
        affectedAchievementIds.forEach(achievementId ->
                events.post(new AchievementProgressChangedEvent(playerId, achievementId)));
    }

    private static void observe(
            AchievementPlayerState state, AchievementStatisticKey key, AchievementChange change) {
        state.observations()
                .computeIfAbsent(key, ignored -> new HashMap<>())
                .merge(change.identity(), change.value(), Math::max);
    }

    private static void increment(AchievementPlayerState state, AchievementStatisticKey key) {
        long previous = state.statistics().getOrDefault(key, 0L);
        long updated = previous == Long.MAX_VALUE ? previous : previous + 1;
        state.statistics().put(key, updated);
    }

    private void evaluate(UUID playerId, AchievementPlayerState state,
            Collection<String> affectedAchievementIds) {
        Queue<String> pendingAchievementIds = new ArrayDeque<>(affectedAchievementIds);
        Set<String> evaluatedAchievementIds = new HashSet<>();
        Map<AchievementStatisticKey, Integer> progress = new HashMap<>();
        while (!pendingAchievementIds.isEmpty()) {
            String achievementId = pendingAchievementIds.remove();
            if (state.unlocks().containsKey(achievementId)) {
                continue;
            }
            Achievement definition = requireDefinition(achievementId);
            // A dependent may become eligible later in this same cascade.
            if (!prerequisitesMet(state, definition)) {
                continue;
            }
            if (!evaluatedAchievementIds.add(achievementId)) {
                continue;
            }
            AchievementRequirement requirement = definition.getRequirement();
            int currentProgress = progress.computeIfAbsent(
                    statisticKey(requirement),
                    ignored -> sourceProgress(playerId, state, requirement));
            if (currentProgress >= requirement.getAmount()) {
                unlock(playerId, achievementId, state);
                pendingAchievementIds.addAll(registry.dependentsOf(achievementId));
            }
        }
    }

    private void unlock(UUID playerId, String achievementId, AchievementPlayerState state) {
        var time = clock.instant();
        state.unlocks().put(achievementId, time);
        playerData.markDirty(playerId);
        events.post(new AchievementUnlockedEvent(playerId, achievementId, time));
    }

    private static AchievementStatisticKey statisticKey(AchievementRequirement requirement) {
        return new AchievementStatisticKey(requirement.getType(), requirement.getTarget());
    }

    private Achievement requireDefinition(String achievementId) {
        return registry.getAchievement(achievementId).orElseThrow(
                () -> new IllegalArgumentException("Unknown achievement: " + achievementId));
    }
}
