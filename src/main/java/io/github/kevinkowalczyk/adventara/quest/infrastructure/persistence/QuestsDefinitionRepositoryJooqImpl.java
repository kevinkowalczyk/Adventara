package io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.QuestDefinitions.QUEST_DEFINITIONS;

@Repository
@RequiredArgsConstructor
public class QuestsDefinitionRepositoryJooqImpl implements QuestDefinitionRepository {

    private final static int TRUE = 1;
    private final static int FALSE = 0;

    private final DSLContext dsl;

    @Override
    public OptionalLong findPlayableIdByKey(String questKey) {
        Long id = dsl.select(QUEST_DEFINITIONS.ID)
                .from(QUEST_DEFINITIONS)
                .where(QUEST_DEFINITIONS.QUEST_KEY.eq(questKey))
                .and(QUEST_DEFINITIONS.DEPRECATED.eq(FALSE))
                .fetchOneInto(Long.class);

        return id == null ? OptionalLong.empty() : OptionalLong.of(id);
    }

    @Override
    public Optional<QuestDefinitionRecord> findByKey(String questKey) {
        return dsl.select(
                        QUEST_DEFINITIONS.QUEST_KEY,
                        QUEST_DEFINITIONS.QUEST_NAME,
                        QUEST_DEFINITIONS.QUEST_TYPE,
                        QUEST_DEFINITIONS.DEPRECATED
                )
                .from(QUEST_DEFINITIONS)
                .where(QUEST_DEFINITIONS.QUEST_KEY.eq(questKey))
                .fetchOptional(record -> new QuestDefinitionRecord(
                        record.get(QUEST_DEFINITIONS.QUEST_KEY),
                        record.get(QUEST_DEFINITIONS.QUEST_NAME),
                        QuestType.valueOf(
                                record.get(QUEST_DEFINITIONS.QUEST_TYPE)
                        ),
                        record.get(QUEST_DEFINITIONS.DEPRECATED) == 1
                ));
    }

    @Override
    public OptionalLong upsert(QuestDefinitionRecord definition) {
        Long id = dsl.insertInto(QUEST_DEFINITIONS)
                .set(QUEST_DEFINITIONS.QUEST_KEY, definition.questKey())
                .set(QUEST_DEFINITIONS.QUEST_NAME, definition.questName())
                .set(QUEST_DEFINITIONS.QUEST_TYPE, definition.questType().name())
                .set(QUEST_DEFINITIONS.DEPRECATED, definition.deprecated() ? 1 : 0)
                .onConflict(QUEST_DEFINITIONS.QUEST_KEY)
                .doUpdate()
                .set(QUEST_DEFINITIONS.QUEST_NAME, definition.questName())
                .set(QUEST_DEFINITIONS.QUEST_TYPE, definition.questType().name())
                .set(QUEST_DEFINITIONS.DEPRECATED, definition.deprecated() ? 1 : 0)
                .returningResult(QUEST_DEFINITIONS.ID)
                .fetchOne(QUEST_DEFINITIONS.ID);

        return id == null
                ? OptionalLong.empty()
                : OptionalLong.of(id);
    }

    @Override
    public OptionalLong findIdByKey(String questKey) {
        Long id = dsl.select(QUEST_DEFINITIONS.ID)
                .from(QUEST_DEFINITIONS)
                .where(QUEST_DEFINITIONS.QUEST_KEY.eq(questKey))
                .fetchOneInto(Long.class);

        return id == null ? OptionalLong.empty() : OptionalLong.of(id);
    }

    @Override
    public void deleteByKey(String questKey) {
        dsl.deleteFrom(QUEST_DEFINITIONS)
                .where(QUEST_DEFINITIONS.QUEST_KEY.eq(questKey))
                .execute();
    }

    @Override
    public int deleteDeprecated() {
        return dsl.deleteFrom(QUEST_DEFINITIONS)
                .where(QUEST_DEFINITIONS.DEPRECATED.eq(TRUE))
                .execute();
    }

    @Override
    public int deleteMissingExcept(Set<String> loadedQuestKeys) {
        if (loadedQuestKeys.isEmpty()) {
            return 0;
        }

        return dsl.deleteFrom(QUEST_DEFINITIONS)
                .where(QUEST_DEFINITIONS.QUEST_KEY.notIn(loadedQuestKeys))
                .execute();
    }
}
