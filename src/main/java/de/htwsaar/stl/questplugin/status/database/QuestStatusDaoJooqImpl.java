package de.htwsaar.stl.questplugin.status.database;

import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerRepository;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@RequiredArgsConstructor
@Repository
public class QuestStatusDaoJooqImpl implements QuestStatusDao {

    private static final Table<Record> QUEST_STATUS = table("questStatus");
    private static final Field<Long> PLAYER_ID = field("player_id", Long.class);
    private static final Field<String> NAME = field("quest_name", String.class);
    private static final Field<String> STATUS = field("quest_status", String.class);
    private static final Field<String> TARGET_TYPE = field("quest_type", String.class);

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;

    @Override
    public void savePlayer(UUID player, Map<String, QuestStatus> statuses) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty() || statuses.isEmpty()) {
            return;
        }

        dsl.batch(
                statuses.entrySet().stream()
                        .map(e ->
                                dsl.update(QUEST_STATUS)
                                        .set(STATUS, e.getValue().toString())
                                        .where(PLAYER_ID.eq(playerId.getAsLong()))
                                        .and(NAME.eq(e.getKey()))
                        )
                        .toList()
        ).execute();
    }

    @Override
    public Set<String> getMissingQuestNames(UUID player, Set<String> questNames) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return new HashSet<>(questNames);
        }

        Set<String> playerQuestNames = dsl.select(NAME)
                .from(QUEST_STATUS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .fetchSet(NAME);

        return questNames.stream()
                .filter(q -> !playerQuestNames.contains(q)) // get all quests that are NOT in database
                .collect(Collectors.toSet());
    }

    @Override
    public void insertQuestStatuses(UUID player, Collection<Quest> quests) {
        if (quests.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        List<Query> queries = new ArrayList<>();
        for (Quest quest : quests) {
            Query query = dsl.insertInto(QUEST_STATUS,
                            PLAYER_ID,
                            NAME,
                            STATUS,
                            TARGET_TYPE)
                    .values(playerId, quest.getName(), QuestStatus.LOCKED.toString(), quest.getQuestType().toString());
            queries.add(query);
        }

        dsl.batch(queries).execute();
    }

    @Override
    public void setQuestStatus(UUID player, String questName, QuestStatus questStatus) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return;
        }

        dsl.update(QUEST_STATUS)
                .set(STATUS, questStatus.toString())
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(NAME.eq(questName))
                .execute();
    }

    @Override
    public Set<QuestStatusSqlRecord> getQuestStatuses(UUID player) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Set.of();
        }

        return dsl.select(NAME, STATUS, TARGET_TYPE)
                .from(QUEST_STATUS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .fetch(record -> new QuestStatusSqlRecord(
                        player,
                        record.get(NAME),
                        QuestStatus.valueOf(record.get(STATUS)),
                        QuestType.valueOf(record.get(TARGET_TYPE))
                ))
                .stream()
                .collect(Collectors.toSet());
    }

    @Override
    public Set<String> getQuestWithStatus(UUID player, QuestStatus questStatus) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Set.of();
        }

        return dsl.select(NAME)
                .from(QUEST_STATUS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(STATUS.eq(questStatus.toString()))
                .fetchSet(NAME);
    }

    @Override
    public QuestStatus getQuestStatus(UUID player, String questName) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return null;
        }

        String status = dsl.select(STATUS)
                .from(QUEST_STATUS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(NAME.eq(questName))
                .fetchOne(STATUS);

        return status == null ? null : QuestStatus.valueOf(status);
    }

    @Override
    public void clearAllQuestStatuses() {
        dsl.deleteFrom(QUEST_STATUS).execute();
    }
}
