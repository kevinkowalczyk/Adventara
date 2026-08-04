package de.htwsaar.stl.questplugin.status.database;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@RequiredArgsConstructor
@Repository
public class QuestStatusDaoJooqImpl implements QuestStatusDao {

    private static final Table<Record> QUEST_STATUS = table("questStatus");
    private static final Field<UUID> USER_ID = field("user_id", String.class).convert(UUID.class, UUID::fromString, UUID::toString);
    private static final Field<String> NAME = field("quest_name", String.class);
    private static final Field<String> STATUS = field("quest_status", String.class);
    private static final Field<String> TARGET_TYPE = field("quest_type", String.class);

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final DSLContext dsl;

    @Override
    public void savePlayer(UUID player, Map<String, QuestStatus> statuses) {
        dsl.batch(
                statuses.entrySet().stream()
                        .map(e ->
                                dsl.update(QUEST_STATUS)
                                        .set(STATUS, e.getValue().toString())
                                        .where(USER_ID.eq(player))
                                        .and(NAME.eq(e.getKey()))
                        )
                        .toList()
        ).execute();
    }

    @Override
    public Set<String> getMissingQuestNames(UUID player, Set<String> questNames) {
        // gets every quest status from given player out of the database
        Set<String> playerQuestNames =  dsl.select()
                .from(QUEST_STATUS)
                .where(USER_ID.eq(player))
                .fetchSet(NAME);

        return questNames.stream()
                .filter(q -> !playerQuestNames.contains(q)) // get all quests that are NOT in database
                .collect(Collectors.toSet()
                );
    }

    @Override
    public void insertQuestStatuses(UUID player, Collection<Quest> quests) {
        quests.forEach(q -> addQuest(player, q));
    }

    @Override
    public void setQuestStatus(UUID player, String questName, QuestStatus questStatus) {
        dsl.update(QUEST_STATUS)
                .set(STATUS, questStatus.toString())
                .where(USER_ID.eq(player))
                .and(NAME.eq(questName))
                .execute();
    }

    @Override
    public Set<QuestStatusSqlRecord> getQuestStatuses(UUID player) {
        return new HashSet<>(dsl.select()
                .from(QUEST_STATUS)
                .where(USER_ID.eq(player))
                .fetchInto(QuestStatusSqlRecord.class));
    }

    @Override
    public Set<String> getQuestWithStatus(UUID player, QuestStatus questStatus) {
        return dsl.select()
                .from(QUEST_STATUS)
                .where(USER_ID.eq(player))
                .and(STATUS.eq(questStatus.toString()))
                .fetchSet(NAME);
    }

    @Override
    public QuestStatus getQuestStatus(UUID player, String questName) {
        QuestStatusSqlRecord record = dsl.select()
                .from(QUEST_STATUS)
                .where(USER_ID.eq(player))
                .and(NAME.eq(questName))
                .fetchOneInto(QuestStatusSqlRecord.class);

        if (record == null) {
            return null;
        }
        return record.questStatus();
    }

    @Override
    public void clearAllQuestStatuses() {
        dsl.deleteFrom(QUEST_STATUS).execute();
    }

    private void addQuest(UUID player, Quest quest) {
        dsl.insertInto(QUEST_STATUS,
                        USER_ID,
                        NAME,
                        STATUS,
                        TARGET_TYPE)
                .values(player, quest.getName(), QuestStatus.LOCKED.toString(), quest.getQuestType().toString())
                .execute();
    }
}