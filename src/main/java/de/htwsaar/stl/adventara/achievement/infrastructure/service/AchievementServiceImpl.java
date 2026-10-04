package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.achievement.domain.events.*;
import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.AchievementRequirementService;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AchievementServiceImpl implements AchievementService {
    private final AchievementCache cache;
    private final AchievementRegistry registry;
    private final AchievementRequirementService requirements;
    private final Clock clock;
    private final PlayerDataCache playerData;
    private final EventBus events;

    @Override public Optional<PlayerAchievement> getPlayerAchievement(UUID player, String id) {
        return cache.getPlayerAchievement(player, id);
    }
    @Override public Collection<PlayerAchievement> getAllAchievements(UUID player) {
        return cache.getAllPlayerAchievements(player);
    }
    @Override public AchievementOverview overview(UUID player) {
        return cache.withPlayer(player, state -> {
            if (!state.ready()) return new AchievementOverview(false, state.loadFailed(), List.of());
            Map<AchievementStatisticKey, Integer> progress = new HashMap<>();
            List<AchievementEntry> entries = new ArrayList<>();
            for (String id : registry.getIds()) {
                Achievement definition = requireDefinition(id);
                var requirement = definition.getRequirement();
                int current = progress.computeIfAbsent(new AchievementStatisticKey(requirement.getType(), requirement.getTarget()),
                        ignored -> sourceProgress(player, state, requirement));
                entries.add(new AchievementEntry(id, definition, current,
                        state.unlocks().keySet().containsAll(definition.getPrerequisites()), state.unlocks().get(id)));
            }
            return new AchievementOverview(true, entries);
        });
    }

    @Override public boolean isReady(UUID player) { return cache.withPlayer(player, AchievementPlayerState::ready); }
    @Override public int getProgress(UUID player, String id) {
        return cache.withPlayer(player, state -> sourceProgress(player, state, requireDefinition(id).getRequirement()));
    }
    @Override public boolean checkRequirementsForAchievement(UUID player, String id) {
        return cache.withPlayer(player, state -> state.ready()
                && state.unlocks().keySet().containsAll(requireDefinition(id).getPrerequisites())
                && getProgress(player, id) >= requireDefinition(id).getRequirement().getAmount());
    }

    @Override public PlayerAchievement unlockAchievement(UUID player, String id) {
        return cache.withPlayer(player, state -> {
            if (state.unlocks().containsKey(id)) return new PlayerAchievement(player, id, state.unlocks().get(id));
            if (!checkRequirementsForAchievement(player, id)) throw new IllegalStateException("Achievement not unlockable: " + id);
            unlock(player, id, state);
            evaluate(player, state, registry.dependentsOf(id));
            return new PlayerAchievement(player, id, state.unlocks().get(id));
        });
    }
    @Override public Optional<PlayerAchievement> tryUnlockAchievement(UUID player, String id) {
        try { return Optional.of(unlockAchievement(player, id)); }
        catch (IllegalStateException exception) { return Optional.empty(); }
    }

    @Override public void completeLoad(UUID player) {
        cache.withPlayer(player, state -> {
            while (!state.pending().isEmpty()) applyChange(player, state, state.pending().remove(), false);
            state.setReady(true);
            state.setLoadFailed(false);
            evaluate(player, state, registry.getIds());
            return null;
        });
    }

    @Override public void requirementChanged(UUID player, AchievementRequirementType type, String target, boolean increment) {
        if (increment && !type.isActionStatistic())
            throw new IllegalArgumentException("Derived requirements cannot receive action increments: " + type);
        cache.withPlayer(player, state -> {
            AchievementChange change = new AchievementChange(type, target, increment);
            if (!state.ready()) state.pending().add(change);
            else applyChange(player, state, change, true);
            return null;
        });
    }

    @Override public void observeSource(UUID player, AchievementRequirementType type, String target, String identity, int value) {
        cache.withPlayer(player, state -> {
            if (!state.ready()) state.pending().add(new AchievementChange(type, target, false, identity, value));
            else applyChange(player, state, new AchievementChange(type, target, false), true);
            return null;
        });
    }

    private int sourceProgress(UUID player, AchievementPlayerState state, AchievementRequirement requirement) {
        var observed = state.observations().getOrDefault(new AchievementStatisticKey(requirement.getType(), requirement.getTarget()), Map.of());
        return Math.max(0, observed.isEmpty() ? requirements.getProgress(player, requirement)
                : requirements.getProgress(player, requirement, observed));
    }

    private void applyChange(UUID player, AchievementPlayerState state, AchievementChange change, boolean evaluate) {
        if (change.identity() != null) {
            observe(state, new AchievementStatisticKey(change.type(), change.target()), change);
            if (!change.target().equals("*")) observe(state, new AchievementStatisticKey(change.type(), "*"), change);
        }
        if (change.increment()) {
            increment(state, new AchievementStatisticKey(change.type(), change.target()));
            if (!change.target().equals("*")) increment(state, new AchievementStatisticKey(change.type(), "*"));
            playerData.markDirty(player);
        }
        if (evaluate) {
            var affected = registry.forRequirement(change.type(), change.target());
            evaluate(player, state, affected);
            affected.forEach(id -> events.post(new AchievementProgressChangedEvent(player, id)));
        }
    }

    private static void observe(AchievementPlayerState state, AchievementStatisticKey key, AchievementChange change) {
        state.observations().computeIfAbsent(key, ignored -> new HashMap<>()).merge(change.identity(), change.value(), Math::max);
    }

    private static void increment(AchievementPlayerState state, AchievementStatisticKey key) {
        state.statistics().compute(key, (ignored, previous) -> previous == null ? 1L
                : previous == Long.MAX_VALUE ? previous : previous + 1);
    }

    private void evaluate(UUID player, AchievementPlayerState state, Collection<String> affected) {
        Queue<String> pending = new ArrayDeque<>(affected);
        Set<String> visited = new HashSet<>();
        Map<AchievementStatisticKey, Integer> progress = new HashMap<>();
        while (!pending.isEmpty()) {
            String id = pending.remove();
            if (state.unlocks().containsKey(id)) continue;
            Achievement definition = requireDefinition(id);
            // A dependent may become eligible later in this same cascade.
            if (!state.unlocks().keySet().containsAll(definition.getPrerequisites())) continue;
            if (!visited.add(id)) continue;
            AchievementRequirement requirement = definition.getRequirement();
            int current = progress.computeIfAbsent(new AchievementStatisticKey(requirement.getType(), requirement.getTarget()),
                    ignored -> sourceProgress(player, state, requirement));
            if (current >= requirement.getAmount()) {
                unlock(player, id, state);
                pending.addAll(registry.dependentsOf(id));
            }
        }
    }

    private void unlock(UUID player, String id, AchievementPlayerState state) {
        var time = clock.instant();
        state.unlocks().put(id, time);
        playerData.markDirty(player);
        events.post(new AchievementUnlockedEvent(player, id, time));
    }

    private Achievement requireDefinition(String id) {
        return registry.getAchievement(id).orElseThrow(() -> new IllegalArgumentException("Unknown achievement: " + id));
    }
}
