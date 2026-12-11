package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.ProgressSnapshot;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.springframework.stereotype.Repository;

import java.util.*;

import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.QuestDefinitions.QUEST_DEFINITIONS;
import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.QuestProgress.QUEST_PROGRESS;

@Repository
@RequiredArgsConstructor
public class QuestProgressDaoJooqImpl implements QuestProgressDao {

    private final int TRUE = 1;
    private final int FALSE = 0;

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;
    private final QuestDefinitionRepository questDefinitionRepository;

    @Override
    public PlayerQuestProgress getActiveQuestProgress(final UUID player) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return PlayerQuestProgress.empty(player);
        }

        Result<Record4<String, String, Integer, String>> rows = dsl
                .select(
                        QUEST_DEFINITIONS.QUEST_KEY,
                        QUEST_PROGRESS.OBJECTIVE_KEY,
                        QUEST_PROGRESS.CURRENT_PROGRESS,
                        QUEST_PROGRESS.MILESTONE
                )
                .from(QUEST_PROGRESS)
                .join(QUEST_DEFINITIONS)
                .on(QUEST_PROGRESS.QUEST_DEFINITION_ID.eq(QUEST_DEFINITIONS.ID))
                .where(QUEST_PROGRESS.PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_DEFINITIONS.DEPRECATED.eq(FALSE))
                .fetch();

        // Group by quest name
        Map<QuestId, Map<ObjectiveKey, Integer>> progressByQuest = new HashMap<>();
        Map<QuestId, Map<ObjectiveKey, QuestProgressMileStone>> milestonesByQuest = new HashMap<>();

        for (Record4<String, String, Integer, String> row : rows) {
            QuestId questId = QuestId.of(row.get(QUEST_DEFINITIONS.QUEST_KEY));
            ObjectiveKey objectiveKey = ObjectiveKey.of(row.get(QUEST_PROGRESS.OBJECTIVE_KEY));

            progressByQuest
                    .computeIfAbsent(questId, k -> new HashMap<>())
                    .put(objectiveKey, row.get(QUEST_PROGRESS.CURRENT_PROGRESS));

            milestonesByQuest
                    .computeIfAbsent(questId, k -> new HashMap<>())
                    .put(objectiveKey, QuestProgressMileStone.valueOf(row.get(QUEST_PROGRESS.MILESTONE)));
        }

        Map<QuestId, QuestProgress> questProgressMap = new HashMap<>();
        for (QuestId questName : progressByQuest.keySet()) {
            questProgressMap.put(
                    questName,
                    new QuestProgress(
                            progressByQuest.get(questName),
                            milestonesByQuest.get(questName)
                    )
            );
        }
        return new PlayerQuestProgress(player, questProgressMap);
    }

    @Override
    public Optional<QuestProgress> getQuestProgress(final UUID player, final QuestId questId) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return Optional.empty();
        }

        OptionalLong questDefinitionId = questDefinitionRepository.findPlayableIdByKey(questId);

        if (questDefinitionId.isEmpty()) {
            return Optional.empty();
        }

        Result<Record3<String, Integer, String>> rows = dsl
                .select(
                        QUEST_PROGRESS.OBJECTIVE_KEY,
                        QUEST_PROGRESS.CURRENT_PROGRESS,
                        QUEST_PROGRESS.MILESTONE
                )
                .from(QUEST_PROGRESS)
                .where(QUEST_PROGRESS.PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_PROGRESS.QUEST_DEFINITION_ID.eq(questDefinitionId.getAsLong()))
                .fetch();

        if (rows.isEmpty()) {
            return Optional.empty();
        }

        Map<ObjectiveKey, Integer> savedProgress = new HashMap<>();
        Map<ObjectiveKey, QuestProgressMileStone> savedMilestones = new HashMap<>();

        // Iterate and add to Map
        for (Record3<String, Integer, String> row : rows) {
            ObjectiveKey objectiveKey = ObjectiveKey.of(row.get(QUEST_PROGRESS.OBJECTIVE_KEY));
            savedProgress.put(objectiveKey, row.get(QUEST_PROGRESS.CURRENT_PROGRESS));
            savedMilestones.put(
                    objectiveKey,
                    QuestProgressMileStone.valueOf(row.get(QUEST_PROGRESS.MILESTONE))
            );
        }

        return Optional.of(
                new QuestProgress(
                        savedProgress,
                        savedMilestones
                )
        );
    }

    @Override
    public void saveQuestProgress(final UUID player, final QuestId questId, final ProgressSnapshot snapshot) {
        if (snapshot.progress().isEmpty()) {
            return;
        }

        OptionalLong questDefinitionId = questDefinitionRepository.findPlayableIdByKey(questId);

        if (questDefinitionId.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        List<Query> queries = new ArrayList<>();

        for (Map.Entry<ObjectiveKey, Integer> entry : snapshot.progress().entrySet()) {
            ObjectiveKey objectiveKey = entry.getKey();
            Integer amount = entry.getValue();
            QuestProgressMileStone milestone = snapshot.milestones()
                    .getOrDefault(objectiveKey, QuestProgressMileStone.NONE);

            queries.add(dsl.insertInto(QUEST_PROGRESS)
                    .set(QUEST_PROGRESS.PLAYER_ID, playerId)
                    .set(QUEST_PROGRESS.QUEST_DEFINITION_ID, questDefinitionId.getAsLong())
                    .set(QUEST_PROGRESS.OBJECTIVE_KEY, objectiveKey.value())
                    .set(QUEST_PROGRESS.CURRENT_PROGRESS, amount)
                    .set(QUEST_PROGRESS.MILESTONE, milestone.name())
                    .onConflict(
                            QUEST_PROGRESS.PLAYER_ID,
                            QUEST_PROGRESS.QUEST_DEFINITION_ID,
                            QUEST_PROGRESS.OBJECTIVE_KEY
                    )
                    .doUpdate()
                    .set(QUEST_PROGRESS.CURRENT_PROGRESS, amount)
                    .set(QUEST_PROGRESS.MILESTONE, milestone.name()));
        }

        if (!queries.isEmpty()) {
            dsl.batch(queries).execute();
        }
    }

    @Override
    public void removeProgress(UUID player, QuestId questId) {
        OptionalLong playerId = playerRepository.findId(player);
        OptionalLong questDefinitionId = questDefinitionRepository.findIdByKey(questId);

        if (playerId.isEmpty() || questDefinitionId.isEmpty()) {
            return;
        }

        dsl.deleteFrom(QUEST_PROGRESS)
                .where(QUEST_PROGRESS.PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_PROGRESS.QUEST_DEFINITION_ID.eq(questDefinitionId.getAsLong()))
                .execute();
    }

    @Override
    public void removeProgressExcept(UUID player, Set<QuestId> keep) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return;
        }

        var deletion = dsl.deleteFrom(QUEST_PROGRESS)
                .where(QUEST_PROGRESS.PLAYER_ID.eq(playerId.getAsLong()));

        if (keep.isEmpty()) {
            deletion.execute();
            return;
        }

        List<String> keptKeys = keep.stream().map(QuestId::value).toList();
        deletion.and(QUEST_PROGRESS.QUEST_DEFINITION_ID.notIn(
                        dsl.select(QUEST_DEFINITIONS.ID)
                                .from(QUEST_DEFINITIONS)
                                .where(QUEST_DEFINITIONS.QUEST_KEY.in(keptKeys))))
                .execute();
    }
}
