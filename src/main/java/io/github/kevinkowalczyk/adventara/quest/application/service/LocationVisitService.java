package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.LocationVisitTracker;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.PlayerPositionSource;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Maintains an immutable startup index of quests with {@code VISIT_LOCATION} objectives and a
 * per-player set of those currently open, so ordinary player movement needs only a map lookup.
 * Progress is recorded only for positions inside an area of one of the player's open quests.
 */
@Service
public class LocationVisitService implements LocationVisitTracker {

    private final Map<QuestId, List<VisitLocationObjective>> visitObjectivesByQuest;
    private final QuestStatusQuery statuses;
    private final QuestProgressQuery progress;
    private final QuestProgressRecorder progressRecorder;
    private final PlayerPositionSource playerPositions;
    private final ConcurrentHashMap<UUID, Set<QuestId>> openQuestsByPlayer = new ConcurrentHashMap<>();

    public LocationVisitService(
            QuestCatalogQuery catalog,
            QuestStatusQuery statuses,
            QuestProgressQuery progress,
            QuestProgressRecorder progressRecorder,
            PlayerPositionSource playerPositions
    ) {
        this.statuses = Objects.requireNonNull(statuses, "statuses");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.progressRecorder = Objects.requireNonNull(progressRecorder, "progressRecorder");
        this.playerPositions = Objects.requireNonNull(playerPositions, "playerPositions");
        this.visitObjectivesByQuest = indexVisitObjectives(Objects.requireNonNull(catalog, "catalog"));
    }

    @Override
    public boolean hasOpenObjectives(UUID player) {
        return player != null && openQuestsByPlayer.containsKey(player);
    }

    @Override
    public void recordArrival(UUID player, WorldPosition position) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(position, "position");
        if (isInsideOpenArea(player, position)) {
            progressRecorder.onLocationVisit(player, position);
        }
    }

    @Override
    public void onPlayerLoaded(UUID player) {
        Objects.requireNonNull(player, "player");
        if (visitObjectivesByQuest.isEmpty()) {
            openQuestsByPlayer.remove(player);
            return;
        }
        Set<QuestId> open = new HashSet<>();
        statuses.allFor(player).statuses().forEach((questId, status) -> {
            if (status == QuestStatus.ACTIVE && hasUnfinishedVisitObjective(player, questId)) {
                open.add(questId);
            }
        });
        if (open.isEmpty()) {
            openQuestsByPlayer.remove(player);
            return;
        }
        openQuestsByPlayer.put(player, Set.copyOf(open));
        checkCurrentPosition(player);
    }

    @Override
    public void onPlayerLeft(UUID player) {
        if (player != null) {
            openQuestsByPlayer.remove(player);
        }
    }

    @Override
    public void onQuestStatusUpdated(UUID player, QuestId questId, QuestStatus status) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(status, "status");
        if (!visitObjectivesByQuest.containsKey(questId)) {
            return;
        }
        if (status == QuestStatus.ACTIVE) {
            if (hasUnfinishedVisitObjective(player, questId)) {
                addTrackedQuest(player, questId);
            } else {
                removeTrackedQuest(player, questId);
            }
        } else {
            removeTrackedQuest(player, questId);
        }
    }

    @Override
    public void onQuestActivated(UUID player, QuestId questId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(questId, "questId");
        if (!visitObjectivesByQuest.containsKey(questId)) {
            return;
        }
        checkCurrentPosition(player);
    }

    @Override
    public void onProgressUpdated(UUID player, QuestId questId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(questId, "questId");
        if (!visitObjectivesByQuest.containsKey(questId)) {
            return;
        }
        if (!hasUnfinishedVisitObjective(player, questId)) {
            removeTrackedQuest(player, questId);
        }
    }

    private void checkCurrentPosition(UUID player) {
        if (!openQuestsByPlayer.containsKey(player)) {
            return;
        }
        playerPositions.currentPosition(player)
                .ifPresent(position -> recordArrival(player, position));
    }

    /** Spares the recorder, which visits every active quest, from movement outside the player's open areas. */
    private boolean isInsideOpenArea(UUID player, WorldPosition position) {
        for (QuestId questId : openQuestsByPlayer.getOrDefault(player, Set.of())) {
            for (VisitLocationObjective objective : visitObjectivesByQuest.get(questId)) {
                if (objective.matches(position)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasUnfinishedVisitObjective(UUID player, QuestId questId) {
        List<VisitLocationObjective> objectives = visitObjectivesByQuest.get(questId);
        if (objectives == null || objectives.isEmpty()) {
            return false;
        }
        Map<ObjectiveKey, Integer> current = progress.progressOf(player, questId);
        return objectives.stream()
                .anyMatch(objective -> current.getOrDefault(objective.getKey(), 0) < objective.getAmount());
    }

    private void addTrackedQuest(UUID player, QuestId questId) {
        openQuestsByPlayer.compute(player, (ignored, existing) -> {
            Set<QuestId> updated = existing == null ? new HashSet<>() : new HashSet<>(existing);
            updated.add(questId);
            return Set.copyOf(updated);
        });
    }

    private void removeTrackedQuest(UUID player, QuestId questId) {
        openQuestsByPlayer.computeIfPresent(player, (ignored, existing) -> {
            if (!existing.contains(questId)) {
                return existing;
            }
            Set<QuestId> updated = new HashSet<>(existing);
            updated.remove(questId);
            return updated.isEmpty() ? null : Set.copyOf(updated);
        });
    }

    private static Map<QuestId, List<VisitLocationObjective>> indexVisitObjectives(QuestCatalogQuery catalog) {
        Map<QuestId, List<VisitLocationObjective>> indexed = new HashMap<>();
        catalog.allQuests().forEach((questId, quest) -> {
            List<VisitLocationObjective> visits = quest.objectives().stream()
                    .filter(VisitLocationObjective.class::isInstance)
                    .map(VisitLocationObjective.class::cast)
                    .toList();
            if (!visits.isEmpty()) {
                indexed.put(questId, visits);
            }
        });
        return Map.copyOf(indexed);
    }
}
