package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementUnlockedEvent;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementPlayerState;
import de.htwsaar.stl.adventara.achievement.domain.model.player.PlayerAchievement;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementEntry;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementChange;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementContext;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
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
            Map<AchievementProgressKey, Integer> progress = new HashMap<>();
            List<AchievementEntry> entries = new ArrayList<>();
            for (String achievementId : registry.getIds()) {
                Achievement definition = requireDefinition(achievementId);
                var requirement = definition.getRequirement();
                int currentProgress = progress.computeIfAbsent(
                        requirement.progressKey(),
                        ignored -> sourceProgress(playerId, state, requirement.progressKey()));

                entries.add(
                        new AchievementEntry(
                                achievementId,
                                definition,
                                currentProgress,
                                prerequisitesMet(state, definition),
                                state.unlocks().get(achievementId)
                        )
                );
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
                        playerId, state,
                        requireDefinition(achievementId).getRequirement().progressKey()));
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
                && definition.getRequirement().isMet(contextFor(
                        playerId, state, definition.getRequirement().progressKey()));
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
    public void recordAction(UUID playerId, AchievementStatisticKey statistic) {
        acceptChange(playerId, new AchievementChange.Action(statistic));
    }

    @Override
    public void sourceChanged(UUID playerId, AchievementProgressKey key) {
        acceptChange(playerId, new AchievementChange.Source(key));
    }

    @Override
    public void observeSource(
            UUID playerId,
            AchievementProgressKey key,
            String identity,
            int value
    ) {
        acceptChange(playerId, new AchievementChange.Observation(key, identity, value));
    }

    private void acceptChange(UUID playerId, AchievementChange change) {
        cache.withPlayer(playerId, state -> {
            if (!state.ready()) {
                state.pending().add(change);
            } else {
                AchievementChange appliedChange = change instanceof AchievementChange.Observation
                        ? new AchievementChange.Source(change.progressKey()) : change;
                applyChange(playerId, state, appliedChange, true);
            }
            return null;
        });
    }

    private int sourceProgress(
            UUID playerId, AchievementPlayerState state, AchievementProgressKey key) {
        var observations = state.observations().getOrDefault(
                key,
                Map.of());
        int currentProgress = observations.isEmpty()
                ? requirements.getProgress(playerId, key)
                : requirements.getProgress(playerId, key, observations);
        return Math.max(0, currentProgress);
    }

    private AchievementContext contextFor(
            UUID playerId, AchievementPlayerState state, AchievementProgressKey key) {
        return new AchievementContext(Map.of(key, sourceProgress(playerId, state, key)));
    }

    private void applyChange(UUID playerId, AchievementPlayerState state,
            AchievementChange change, boolean evaluateAchievements) {
        recordObservations(state, change);
        if (change instanceof AchievementChange.Action action) {
            incrementStatistics(state, action.statistic());
            playerData.markDirty(playerId);
        }
        if (evaluateAchievements) {
            evaluateChangedRequirement(playerId, state, change);
        }
    }

    private static void recordObservations(AchievementPlayerState state, AchievementChange change) {
        if (!(change instanceof AchievementChange.Observation observation)) {
            return;
        }
        AchievementProgressKey key = observation.progressKey();
        observe(state, key, observation);
        if (key.supportsAggregate()) {
            observe(state, key.aggregate(), observation);
        }
    }

    private static void incrementStatistics(
            AchievementPlayerState state, AchievementStatisticKey key) {
        increment(state, key);
        if (key.progressKey().supportsAggregate()) {
            increment(state, key.aggregate());
        }
    }

    private void evaluateChangedRequirement(
            UUID playerId,
            AchievementPlayerState state,
            AchievementChange change
    ) {
        Collection<String> affectedAchievementIds = registry.forRequirement(change.progressKey());
        evaluate(playerId, state, affectedAchievementIds);

        affectedAchievementIds.forEach(achievementId ->
                events.post(new AchievementProgressChangedEvent(playerId, achievementId)));
    }

    private static void observe(AchievementPlayerState state, AchievementProgressKey key,
            AchievementChange.Observation observation) {
        state.observations()
                .computeIfAbsent(key, ignored -> new HashMap<>())
                .merge(observation.identity(), observation.value(), Math::max);
    }

    private static void increment(AchievementPlayerState state, AchievementStatisticKey key) {
        long previous = state.statistics().getOrDefault(key, 0L);
        long updated = previous == Long.MAX_VALUE ? previous : previous + 1;
        state.statistics().put(key, updated);
    }

    private void evaluate(
            UUID playerId,
            AchievementPlayerState state,
            Collection<String> affectedAchievementIds
    ) {
        Queue<String> pendingAchievementIds = new ArrayDeque<>(affectedAchievementIds);
        Set<String> evaluatedAchievementIds = new HashSet<>();
        Map<AchievementProgressKey, AchievementContext> contexts = new HashMap<>();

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
            AchievementContext context = contexts.computeIfAbsent(
                    requirement.progressKey(), key -> contextFor(playerId, state, key));
            if (requirement.isMet(context)) {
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

    private Achievement requireDefinition(String achievementId) {
        return registry.getAchievement(achievementId).orElseThrow(
                () -> new IllegalArgumentException("Unknown achievement: " + achievementId));
    }
}
