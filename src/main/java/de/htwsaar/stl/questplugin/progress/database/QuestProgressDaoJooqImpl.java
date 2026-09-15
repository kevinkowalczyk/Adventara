package de.htwsaar.stl.questplugin.progress.database;

import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerRepository;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.ProgressSnapshot;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
@Primary
@RequiredArgsConstructor
public class QuestProgressDaoJooqImpl implements QuestProgressDao {

    private static final Table<Record> QUEST_PROGRESS = table("questProgress");
    private static final Field<Long> PLAYER_ID = field("player_id", Long.class);
    private static final Field<String> QUEST_NAME = field("quest_name", String.class);
    private static final Field<String> OBJECTIVE_TITLE = field("objective_title", String.class);
    private static final Field<Integer> CURRENT_PROGRESS = field("current_progress", Integer.class);
    private static final Field<String> MILESTONE = field("milestone", String.class);

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;

    @Override
    public Map<String, QuestProgress> getActiveQuestProgress(final UUID player) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Map.of();
        }

        Result<Record4<String, String, Integer, String>> rows = dsl
                .select(QUEST_NAME, OBJECTIVE_TITLE, CURRENT_PROGRESS, MILESTONE)
                .from(QUEST_PROGRESS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .fetch();

        // Group by quest name
        Map<String, Map<String, Integer>> progressByQuest = new HashMap<>();
        Map<String, Map<String, QuestProgressMileStone>> milestonesByQuest = new HashMap<>();

        for (Record4<String, String, Integer, String> row : rows) {
            String questName = row.get(QUEST_NAME);
            String objectiveTitle = row.get(OBJECTIVE_TITLE);

            progressByQuest
                    .computeIfAbsent(questName, k -> new HashMap<>())
                    .put(objectiveTitle, row.get(CURRENT_PROGRESS));

            milestonesByQuest
                    .computeIfAbsent(questName, k -> new HashMap<>())
                    .put(objectiveTitle, QuestProgressMileStone.valueOf(row.get(MILESTONE)));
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
    public Optional<QuestProgress> getQuestProgress(final UUID player, final String questName) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Optional.empty();
        }

        // One Query to get Title, Progress and Milestone.
        Result<Record3<String, Integer, String>> rows = dsl
                .select(OBJECTIVE_TITLE, CURRENT_PROGRESS, MILESTONE)
                .from(QUEST_PROGRESS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_NAME.eq(questName))
                .fetch();

        if (rows.isEmpty()) {
            return Optional.empty();
        }

        Map<String, Integer> savedProgress = new HashMap<>();
        Map<String, QuestProgressMileStone> savedMilestones = new HashMap<>();

        // Iterate and add to Map
        for (Record3<String, Integer, String> row : rows) {
            String objectiveTitle = row.get(OBJECTIVE_TITLE);
            savedProgress.put(objectiveTitle, row.get(CURRENT_PROGRESS));
            savedMilestones.put(objectiveTitle, QuestProgressMileStone.valueOf(row.get(MILESTONE)));
        }

        return Optional.of(new QuestProgress(savedProgress, savedMilestones));
    }

    @Override
    public void saveQuestProgress(final UUID player, final String questName, final ProgressSnapshot snapshot) {
        if (snapshot.progress().isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        List<Query> queries = snapshot.progress().entrySet().stream()
                .map(entry -> {

                    String objectiveTitle = entry.getKey();
                    Integer amount = entry.getValue();

                    QuestProgressMileStone milestone = snapshot.milestones().getOrDefault
                            (objectiveTitle, QuestProgressMileStone.NONE);

                    return dsl.insertInto(QUEST_PROGRESS)
                            .set(PLAYER_ID, playerId)
                            .set(QUEST_NAME, questName)
                            .set(OBJECTIVE_TITLE, objectiveTitle)
                            .set(CURRENT_PROGRESS, amount)
                            .set(MILESTONE, milestone.name())
                            .onDuplicateKeyUpdate()
                            .set(CURRENT_PROGRESS, amount)
                            .set(MILESTONE, milestone.name());
                })
                .collect(Collectors.toList());

        if (!queries.isEmpty()) {
            dsl.batch(queries).execute();
        }
    }

    @Override
    public void removeProgress(UUID player, String questName) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return;
        }

        dsl.deleteFrom(QUEST_PROGRESS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_NAME.eq(questName))
                .execute();
    }
}
