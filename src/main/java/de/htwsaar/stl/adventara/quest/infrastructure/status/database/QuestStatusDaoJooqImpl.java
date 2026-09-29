package de.htwsaar.stl.adventara.quest.infrastructure.status.database;

import de.htwsaar.stl.adventara.playerdata.persistence.PlayerRepository;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.model.QuestStatusSqlRecord;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static de.htwsaar.stl.adventara.jooq.generated.tables.QuestDefinitions.QUEST_DEFINITIONS;
import static de.htwsaar.stl.adventara.jooq.generated.tables.QuestStatus.QUEST_STATUS;

@Repository
@RequiredArgsConstructor
public class QuestStatusDaoJooqImpl implements QuestStatusDao {

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;
    private final QuestDefinitionRepository questDefinitionRepository;

    @Override
    public void savePlayer(UUID player, Map<String, QuestStatus> statuses) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty() || statuses.isEmpty()) {
            return;
        }

        List<Query> queries = new ArrayList<>();

        for (Map.Entry<String, QuestStatus> entry : statuses.entrySet()) {
            OptionalLong questDefinitionId =
                    questDefinitionRepository.findIdByKey(entry.getKey());

            if (questDefinitionId.isEmpty()) {
                continue;
            }

            queries.add(
                    dsl.update(QUEST_STATUS)
                            .set(QUEST_STATUS.QUEST_STATUS_, entry.getValue().name())
                            .where(QUEST_STATUS.PLAYER_ID.eq(playerId.getAsLong()))
                            .and(QUEST_STATUS.QUEST_DEFINITION_ID.eq(questDefinitionId.getAsLong()))
            );
        }

        if (!queries.isEmpty()) {
            dsl.batch(queries).execute();
        }
    }

    @Override
    public Set<String> getMissingQuestKeys(UUID player, Set<String> questKeys) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return new HashSet<>(questKeys);
        }

        Set<String> existingQuestKeys = dsl
                .select(QUEST_DEFINITIONS.QUEST_KEY)
                .from(QUEST_STATUS)
                .join(QUEST_DEFINITIONS)
                .on(QUEST_STATUS.QUEST_DEFINITION_ID.eq(QUEST_DEFINITIONS.ID))
                .where(QUEST_STATUS.PLAYER_ID.eq(playerId.getAsLong()))
                .fetchSet(QUEST_DEFINITIONS.QUEST_KEY);

        return questKeys.stream()
                .filter(questKey -> !existingQuestKeys.contains(questKey))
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
            OptionalLong questDefinitionId =
                    questDefinitionRepository.findIdByKey(quest.getId());

            if (questDefinitionId.isEmpty()) {
                continue;
            }

            Query query = dsl.insertInto(
                            QUEST_STATUS,
                            QUEST_STATUS.PLAYER_ID,
                            QUEST_STATUS.QUEST_DEFINITION_ID,
                            QUEST_STATUS.QUEST_STATUS_
                    )
                    .values(
                            playerId,
                            questDefinitionId.getAsLong(),
                            QuestStatus.LOCKED.toString()
                    );

            queries.add(query);
        }

        if (!queries.isEmpty()) {
            dsl.batch(queries).execute();
        }
    }

    @Override
    public void setQuestStatus(
            UUID player,
            String questKey,
            QuestStatus questStatus
    ) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return;
        }

        OptionalLong questDefinitionId =
                questDefinitionRepository.findIdByKey(questKey);

        if (questDefinitionId.isEmpty()) {
            return;
        }

        dsl.update(QUEST_STATUS)
                .set(QUEST_STATUS.QUEST_STATUS_, questStatus.name())
                .where(QUEST_STATUS.PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_STATUS.QUEST_DEFINITION_ID.eq(questDefinitionId.getAsLong()))
                .execute();
    }

    @Override
    public Set<QuestStatusSqlRecord> getQuestStatuses(UUID player) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return Set.of();
        }

        return new HashSet<>(dsl.select(
                        QUEST_DEFINITIONS.QUEST_KEY,
                        QUEST_STATUS.QUEST_STATUS_,
                        QUEST_DEFINITIONS.QUEST_TYPE
                )
                .from(QUEST_STATUS)
                .join(QUEST_DEFINITIONS)
                .on(QUEST_STATUS.QUEST_DEFINITION_ID.eq(QUEST_DEFINITIONS.ID))
                .where(QUEST_STATUS.PLAYER_ID.eq(playerId.getAsLong()))
                .fetch(record -> new QuestStatusSqlRecord(
                        player,
                        record.get(QUEST_DEFINITIONS.QUEST_KEY),
                        QuestStatus.valueOf(record.get(QUEST_STATUS.QUEST_STATUS_)),
                        QuestType.valueOf(record.get(QUEST_DEFINITIONS.QUEST_TYPE))
                )));
    }

    @Override
    public Set<String> getQuestWithStatus(
            UUID player,
            QuestStatus questStatus
    ) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return Set.of();
        }

        return dsl.select(QUEST_DEFINITIONS.QUEST_KEY)
                .from(QUEST_STATUS)
                .join(QUEST_DEFINITIONS)
                .on(QUEST_STATUS.QUEST_DEFINITION_ID.eq(QUEST_DEFINITIONS.ID))
                .where(QUEST_STATUS.PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_STATUS.QUEST_STATUS_.eq(questStatus.name()))
                .fetchSet(QUEST_DEFINITIONS.QUEST_KEY);
    }

    @Override
    public QuestStatus getQuestStatus(
            UUID player,
            String questKey
    ) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return null;
        }

        OptionalLong questDefinitionId =
                questDefinitionRepository.findIdByKey(questKey);

        if (questDefinitionId.isEmpty()) {
            return null;
        }

        String status = dsl.select(QUEST_STATUS.QUEST_STATUS_)
                .from(QUEST_STATUS)
                .where(QUEST_STATUS.PLAYER_ID.eq(playerId.getAsLong()))
                .and(QUEST_STATUS.QUEST_DEFINITION_ID.eq(questDefinitionId.getAsLong()))
                .fetchOne(QUEST_STATUS.QUEST_STATUS_);

        return status == null
                ? null
                : QuestStatus.valueOf(status);
    }

    @Override
    public void clearAllQuestStatuses() {
        dsl.deleteFrom(QUEST_STATUS).execute();
    }
}
