package io.github.kevinkowalczyk.adventara.achievement.application.service;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementProgressRecorder;
import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementUnlockedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementPlayerState;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementChange;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.service.AchievementEvaluator;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AchievementProgressService
        implements AchievementProgressRecorder, AchievementLoadCompletion {
    private final AchievementStateStore store;
    private final AchievementDefinitionSource definitions;
    private final AchievementSourceProgress sources;
    private final Clock clock;
    private final DomainEventPublisher events;
    private final AchievementEvaluator evaluator;

    public AchievementProgressService(
            AchievementStateStore store,
            AchievementDefinitionSource definitions,
            AchievementSourceProgress sources,
            Clock clock,
            DomainEventPublisher events
    ) {
        this.store = store;
        this.definitions = definitions;
        this.sources = sources;
        this.clock = clock;
        this.events = events;
        this.evaluator = new AchievementEvaluator(definitions);
    }

    @Override
    public void completeLoad(UUID playerId) {
        store.withPlayer(playerId, state -> {
            while (!state.pending().isEmpty()) {
                applyChange(playerId, state, state.pending().remove(), false);
            }
            state.setReady(true);
            state.setLoadFailed(false);
            evaluate(playerId, state, definitions.getIds());
            return null;
        });
    }

    @Override
    public void recordBlockAction(UUID playerId, BlockSource source) {
        acceptChange(playerId, new AchievementChange.BlockAction(source));
    }

    @Override
    public void recordAction(UUID playerId, AchievementStatisticKey statistic) {
        acceptChange(playerId, new AchievementChange.Action(statistic));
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
        if (definitions.getIds().isEmpty()) {
            // Without achievements nothing reads the progress, so it is not counted or stored either.
            return;
        }
        store.withPlayer(playerId, state -> {
            if (!state.ready()) {
                state.pending().add(change);
            } else {
                AchievementChange appliedChange = change instanceof AchievementChange.Observation
                        ? new AchievementChange.Source(change.progressKey())
                        : change;

                applyChange(playerId, state, appliedChange, true);
            }
            return null;
        });
    }

    private void applyChange(
            UUID playerId,
            AchievementPlayerState state,
            AchievementChange change,
            boolean evaluateAchievements
    ) {
        if (change instanceof AchievementChange.BlockAction blockAction) {
            applyBlockAction(playerId, state, blockAction.source(), evaluateAchievements);
            return;
        }
        recordObservations(state, change);
        if (change instanceof AchievementChange.Action(AchievementStatisticKey statistic)) {
            incrementStatistics(state, statistic);
            store.markDirty(playerId);
        }
        if (evaluateAchievements) {
            evaluateChangedRequirement(playerId, state, change);
        }
    }

    /** Applies all counters before evaluating the union of affected achievements once. */
    private void applyBlockAction(UUID playerId, AchievementPlayerState state,
                                  BlockSource source, boolean evaluateAchievements) {
        List<AchievementStatisticKey> counters = new ArrayList<>();
        counters.add(new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(source.key())));
        source.tags().forEach(tag -> counters.add(new AchievementStatisticKey(
                ActionStatisticType.BLOCK_BROKEN, new AchievementTarget.BlockTag(tag))));
        counters.add(new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                AchievementTarget.All.INSTANCE));
        counters.forEach(counter -> increment(state, counter));
        store.markDirty(playerId);
        if (evaluateAchievements) {
            Set<String> affected = new LinkedHashSet<>();
            counters.forEach(counter -> affected.addAll(definitions.forRequirement(counter.progressKey())));
            evaluate(playerId, state, affected);
            affected.forEach(id -> events.publish(new AchievementProgressChangedEvent(playerId, id)));
        }
    }

    private static void recordObservations(
            AchievementPlayerState state,
            AchievementChange change
    ) {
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
            AchievementPlayerState state,
            AchievementStatisticKey key
    ) {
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
        Collection<String> affectedAchievementIds = definitions.forRequirement(change.progressKey());
        evaluate(playerId, state, affectedAchievementIds);

        affectedAchievementIds.forEach(achievementId ->
                events.publish(new AchievementProgressChangedEvent(playerId, achievementId)));
    }

    private static void observe(
            AchievementPlayerState state,
            AchievementProgressKey key,
            AchievementChange.Observation observation
    ) {
        state.observations()
                .computeIfAbsent(key, ignored -> new HashMap<>())
                .merge(observation.identity(), observation.value(), Math::max);
    }

    private static void increment(
            AchievementPlayerState state,
            AchievementStatisticKey key
    ) {
        long previous = state.statistics().getOrDefault(key, 0L);
        long updated = previous == Long.MAX_VALUE ? previous : previous + 1;
        state.statistics().put(key, updated);
    }

    private void evaluate(
            UUID playerId,
            AchievementPlayerState state,
            Collection<String> affectedAchievementIds
    ) {
        evaluator.evaluate(affectedAchievementIds, state.unlocks().keySet(),
                key -> sources.read(playerId, state, key),
                achievementId -> unlock(playerId, achievementId, state));
    }

    private void unlock(
            UUID playerId,
            String achievementId,
            AchievementPlayerState state
    ) {
        Instant time = clock.instant();
        state.unlocks().put(achievementId, time);
        store.markDirty(playerId);

        events.publish(
                new AchievementUnlockedEvent(
                        playerId, achievementId, time
                )
        );
    }
}
