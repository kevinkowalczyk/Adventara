package io.github.kevinkowalczyk.adventara.achievement.application.service;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementPrerequisite;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementOverviewQuery;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.service.AchievementEvaluator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Builds display snapshots under the player's coordination boundary without side effects. */
@Service
public class AchievementOverviewService implements AchievementOverviewQuery {
    private final AchievementStateStore store;
    private final AchievementDefinitionSource definitions;
    private final AchievementSourceProgress sources;
    private final AchievementEvaluator evaluator;

    public AchievementOverviewService(
            AchievementStateStore store,
            AchievementDefinitionSource definitions,
            AchievementSourceProgress sources
    ) {
        this.store = store;
        this.definitions = definitions;
        this.sources = sources;
        this.evaluator = new AchievementEvaluator(definitions);
    }

    @Override
    public AchievementOverview overview(UUID playerId) {
        return store.withPlayer(playerId, state -> {
            if (!state.ready()) {
                return new AchievementOverview(false, state.loadFailed(), List.of());
            }

            Map<AchievementProgressKey, Integer> progress = new HashMap<>();
            List<AchievementEntry> entries = new ArrayList<>();

            for (String achievementId : definitions.getIds()) {
                Achievement definition = definitions.getAchievement(achievementId).orElseThrow(
                        () -> new IllegalArgumentException("Unknown achievement: " + achievementId));
                AchievementProgressKey key = definition.requirement().progressKey();
                int currentProgress = progress.computeIfAbsent(
                        key, ignored -> sources.read(playerId, state, key));

                entries.add(new AchievementEntry(
                        achievementId,
                        definition,
                        currentProgress,
                        evaluator.prerequisitesMet(definition, state.unlocks().keySet()),
                        state.unlocks().get(achievementId),
                        definition.prerequisites().stream().sorted()
                                .map(id -> new AchievementPrerequisite(
                                        definitions.getAchievement(id).map(Achievement::title).orElse(id),
                                        state.unlocks().containsKey(id)))
                                .toList()));
            }
            return new AchievementOverview(true, entries);
        });
    }
}
