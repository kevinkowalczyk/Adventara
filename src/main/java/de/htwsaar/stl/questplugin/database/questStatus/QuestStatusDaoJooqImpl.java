package de.htwsaar.stl.questplugin.database.questStatus;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@RequiredArgsConstructor
@Component
public class QuestStatusDaoJooqImpl implements QuestStatusDao {

    private static final Table<Record> TABLE_NAME = table("questStatus");
    private static final Field<Object> USER_ID = field("user_id");
    private static final Field<Object> NAME = field("quest_name");
    private static final Field<Object> STATUS = field("quest_status");
    private static final Field<Object> TARGET_TYPE = field("quest_type");

    private final DSLContext dsl;

    @Override
    public void addAllQuests(UUID player, Map<String, Quest> quests) {
        List<QuestStatusSqlRecord> playerQuests= dsl.select()
                .from(TABLE_NAME)
                .where(USER_ID.eq(player))
                .fetchInto(QuestStatusSqlRecord.class);

        List<String> playerQuestNames = playerQuests.stream()
                .map(QuestStatusSqlRecord::questName)
                .toList();

        List<String> missingQuests = quests.keySet()
                .stream()
                .filter(qn -> !playerQuestNames.contains(qn))
                .toList();

        missingQuests
                .forEach(qn -> addQuest(player, quests.get(qn)));
    }

    @Override
    public QuestStatus getStatus(UUID player, String questName) {
        QuestStatusSqlRecord record = dsl.select()
                .from(TABLE_NAME)
                .where(USER_ID.eq(player))
                .and(NAME.eq(questName))
                .fetchOneInto(QuestStatusSqlRecord.class);
        if (record == null) {
            return null;
        }
        return record.questStatus();
    }

    private void addQuest(UUID player, Quest quest) {
        dsl.insertInto(TABLE_NAME,
                        USER_ID,
                        NAME,
                        STATUS,
                        TARGET_TYPE)
                .values(player, quest.getName(), QuestStatus.LOCKED.toString(), quest.getQuestType().toString())
                .execute();
    }

    @Override
    public void clearAllQuests() {
        dsl.deleteFrom(TABLE_NAME).execute();
    }
}
