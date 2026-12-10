package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.model.QuestStatusSqlRecord;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.QuestDefinitions.QUEST_DEFINITIONS;
import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.QuestStatus.QUEST_STATUS;

@Repository
@RequiredArgsConstructor
public class QuestStatusDaoJooqImpl implements QuestStatusDao {

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;
    private final QuestDefinitionRepository questDefinitionRepository;

    @Override
    public void savePlayer(PlayerQuestStatuses snapshot) {
        UUID player = snapshot.player();
        Map<QuestId, QuestStatus> statuses = snapshot.statuses();
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty() || statuses.isEmpty()) {
            return;
        }

        List<Query> queries = new ArrayList<>();

        for (Map.Entry<QuestId, QuestStatus> entry : statuses.entrySet()) {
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
    public void insertInitial(UUID player, Collection<QuestId> questIds) {
        if (questIds.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);

        List<Query> queries = new ArrayList<>();

        for (QuestId questId : questIds) {
            OptionalLong questDefinitionId =
                    questDefinitionRepository.findIdByKey(questId);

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
    public PlayerQuestStatuses getPlayerStatuses(UUID player) {
        Map<QuestId, QuestStatus> statuses = getQuestStatuses(player).stream()
                .collect(Collectors.toMap(
                        QuestStatusSqlRecord::questId,
                        QuestStatusSqlRecord::questStatus));
        return new PlayerQuestStatuses(player, statuses);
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
                        QuestId.of(record.get(QUEST_DEFINITIONS.QUEST_KEY)),
                        QuestStatus.valueOf(record.get(QUEST_STATUS.QUEST_STATUS_)),
                        QuestType.valueOf(record.get(QUEST_DEFINITIONS.QUEST_TYPE))
                )));
    }

    @Override
    public QuestStatus getQuestStatus(
            UUID player,
            QuestId questId
    ) {
        OptionalLong playerId = playerRepository.findId(player);

        if (playerId.isEmpty()) {
            return null;
        }

        OptionalLong questDefinitionId =
                questDefinitionRepository.findIdByKey(questId);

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
