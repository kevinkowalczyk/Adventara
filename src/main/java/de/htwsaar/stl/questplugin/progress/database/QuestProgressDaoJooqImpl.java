package de.htwsaar.stl.questplugin.progress.database;

import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.util.*;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
@Primary
@RequiredArgsConstructor
public class QuestProgressDaoJooqImpl implements QuestProgressDao {

    private static final Table<Record> QUEST_PROGRESS = table("questProgress");
    private static final Field<UUID> USER_ID = field("user_id", String.class).convert(UUID.class, UUID::fromString, UUID::toString);
    private static final Field<String> QUEST_NAME = field("quest_name", String.class);
    private static final Field<String> OBJECTIVE_TITLE = field("objective_title", String.class);
    private static final Field<Integer> CURRENT_PROGRESS = field("current_progress", Integer.class);

    private final DSLContext dsl;

    @Override
    public Map<String, QuestProgress> getActiveQuestProgress(final UUID player) {
        List<String> questNames = dsl.selectDistinct(QUEST_NAME)
                .from(QUEST_PROGRESS)
                .where(USER_ID.eq(player))
                .fetch(QUEST_NAME);

        Map<String, QuestProgress> questProgressMap = new HashMap<>();

        for (String questName : questNames) {
            getQuestProgress(player, questName)
                    .ifPresent(progress -> questProgressMap.put(questName, progress));
        }
        return questProgressMap;
    }

    @Override
    public Optional<QuestProgress> getQuestProgress(final UUID player, final String questName) {
        final Map<String, Integer> savedProgress = dsl.select(OBJECTIVE_TITLE, CURRENT_PROGRESS)
                .from(QUEST_PROGRESS)
                .where(USER_ID.eq(player))
                .and(QUEST_NAME.eq(questName))
                .fetchMap(OBJECTIVE_TITLE, CURRENT_PROGRESS);

        if (savedProgress.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new QuestProgress(savedProgress));
    }

    @Override
    public void saveQuestProgress(final UUID player, final String questName, final QuestProgress progress) {
        progress.asMap().forEach((objectiveTitle, amount) ->
                dsl.insertInto(QUEST_PROGRESS)
                        .set(USER_ID, player)
                        .set(QUEST_NAME, questName)
                        .set(OBJECTIVE_TITLE, objectiveTitle)
                        .set(CURRENT_PROGRESS, amount)
                        .onDuplicateKeyUpdate()
                        .set(CURRENT_PROGRESS, amount)
                        .execute());
    }

//    @Override
//    public void empty() {
//        dsl.deleteFrom(QUEST_PROGRESS)
//                .execute();
//    }
}
