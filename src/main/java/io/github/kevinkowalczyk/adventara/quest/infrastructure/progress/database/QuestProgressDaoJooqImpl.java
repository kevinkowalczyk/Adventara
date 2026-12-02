package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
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
    public Map<String, QuestProgress> getActiveQuestProgress(final UUID player) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return Map.of();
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
        Map<String, Map<String, Integer>> progressByQuest = new HashMap<>();
        Map<String, Map<String, QuestProgressMileStone>> milestonesByQuest = new HashMap<>();

        for (Record4<String, String, Integer, String> row : rows) {
            String questKey = row.get(QUEST_DEFINITIONS.QUEST_KEY);
            String objectiveKey = row.get(QUEST_PROGRESS.OBJECTIVE_KEY);

            progressByQuest
                    .computeIfAbsent(questKey, k -> new HashMap<>())
                    .put(objectiveKey, row.get(QUEST_PROGRESS.CURRENT_PROGRESS));

            milestonesByQuest
                    .computeIfAbsent(questKey, k -> new HashMap<>())
                    .put(objectiveKey, QuestProgressMileStone.valueOf(row.get(QUEST_PROGRESS.MILESTONE)));
        }

        Map<String, QuestProgress> questProgressMap = new HashMap<>();
        for (String questName : progressByQuest.keySet()) {
            questProgressMap.put(
                    questName,
                    new QuestProgress(
                            progressByQuest.get(questName),
                            milestonesByQuest.get(questName)
                    )
            );
        }
        return questProgressMap;
    }

    @Override
    public Optional<QuestProgress> getQuestProgress(final UUID player, final String questKey) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return Optional.empty();
        }

        OptionalLong questDefinitionId = questDefinitionRepository.findPlayableIdByKey(questKey);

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

        Map<String, Integer> savedProgress = new HashMap<>();
        Map<String, QuestProgressMileStone> savedMilestones = new HashMap<>();

        // Iterate and add to Map
        for (Record3<String, Integer, String> row : rows) {
            String objectiveKey = row.get(QUEST_PROGRESS.OBJECTIVE_KEY);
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
    public void saveQuestProgress(final UUID player, final String questKey, final ProgressSnapshot snapshot) {
        if (snapshot.progress().isEmpty()) {
            return;
        }

        OptionalLong questDefinitionId = questDefinitionRepository.findPlayableIdByKey(questKey);

        if (questDefinitionId.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        List<Query> queries = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : snapshot.progress().entrySet()) {
            String objectiveKey = entry.getKey();
            Integer amount = entry.getValue();
            QuestProgressMileStone milestone = snapshot.milestones()
                    .getOrDefault(objectiveKey, QuestProgressMileStone.NONE);

            queries.add(dsl.insertInto(QUEST_PROGRESS)
                    .set(QUEST_PROGRESS.PLAYER_ID, playerId)
                    .set(QUEST_PROGRESS.QUEST_DEFINITION_ID, questDefinitionId.getAsLong())
                    .set(QUEST_PROGRESS.OBJECTIVE_KEY, objectiveKey)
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
    public void removeProgress(UUID player, String questKey) {
        OptionalLong playerId = playerRepository.findId(player);
        OptionalLong questDefinitionId = questDefinitionRepository.findIdByKey(questKey);

        if (playerId.isEmpty() || questDefinitionId.isEmpty()) {
            return;
        }

        dsl.deleteFrom(QUEST_PROGRESS)
                .where(QUEST_PROGRESS.PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_PROGRESS.QUEST_DEFINITION_ID.eq(questDefinitionId.getAsLong()))
                .execute();
    }
}
