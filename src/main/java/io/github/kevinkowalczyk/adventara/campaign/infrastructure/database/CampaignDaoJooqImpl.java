package io.github.kevinkowalczyk.adventara.campaign.infrastructure.database;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

/** jOOQ implementation for the {@code player_campaigns} status table. */
@Repository
@RequiredArgsConstructor
public class CampaignDaoJooqImpl implements CampaignDao {

    private static final Table<Record> PLAYER_CAMPAIGNS = table("player_campaigns");
    private static final Table<Record> PLAYER_TRACKED_CAMPAIGN = table("player_tracked_campaign");
    private static final Field<Long> PLAYER_ID = field("player_id", Long.class);
    private static final Field<String> CAMPAIGN_ID = field("campaign_id", String.class);
    private static final Field<String> STATUS = field("status", String.class);

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;

    @Override
    public void savePlayer(PlayerCampaignStatuses snapshot) {
        OptionalLong playerId = playerRepository.findId(snapshot.player());
        Map<CampaignId, CampaignStatus> statuses = snapshot.statuses();
        if (playerId.isEmpty() || statuses.isEmpty()) {
            return;
        }

        List<Query> updates = new ArrayList<>(statuses.size());
        for (Map.Entry<CampaignId, CampaignStatus> entry : statuses.entrySet()) {
            updates.add(dsl.update(PLAYER_CAMPAIGNS)
                    .set(STATUS, entry.getValue().name())
                    .where(PLAYER_ID.eq(playerId.getAsLong()))
                    .and(CAMPAIGN_ID.eq(entry.getKey().value())));
        }

        dsl.batch(updates).execute();
    }

    @Override
    public Collection<CampaignId> getMissingCampaignIds(UUID player, Collection<CampaignId> campaignIds) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Set.copyOf(campaignIds);
        }

        Set<CampaignId> persistedCampaignIds = fetchCampaignIds(dsl.select(CAMPAIGN_ID)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong())));

        Set<CampaignId> missingCampaignIds = new LinkedHashSet<>(campaignIds);
        missingCampaignIds.removeAll(persistedCampaignIds);
        return Set.copyOf(missingCampaignIds);
    }

    @Override
    public void insertInitial(UUID player, Collection<CampaignId> campaignIds) {
        if (campaignIds.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        List<Query> inserts = new ArrayList<>(campaignIds.size());

        for (CampaignId campaignId : campaignIds) {
            inserts.add(dsl.insertInto(PLAYER_CAMPAIGNS, PLAYER_ID, CAMPAIGN_ID, STATUS)
                    .values(playerId, campaignId.value(), CampaignStatus.LOCKED.name())
                    .onConflict(PLAYER_ID, CAMPAIGN_ID)
                    .doNothing());
        }

        dsl.batch(inserts).execute();
    }

    @Override
    public Optional<CampaignStatus> getCampaignStatus(UUID player, CampaignId campaignId) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Optional.empty();
        }

        String status = dsl.select(STATUS)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(CAMPAIGN_ID.eq(campaignId.value()))
                .fetchOne(STATUS);

        return Optional.ofNullable(status).map(CampaignStatus::valueOf);
    }

    @Override
    public void setCampaignStatus(UUID player, CampaignId campaignId, CampaignStatus status) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return;
        }

        dsl.update(PLAYER_CAMPAIGNS)
                .set(STATUS, status.name())
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(CAMPAIGN_ID.eq(campaignId.value()))
                .execute();
    }

    @Override
    public PlayerCampaignStatuses getCampaignStatuses(UUID player) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return PlayerCampaignStatuses.empty(player);
        }

        Map<CampaignId, CampaignStatus> statuses = new LinkedHashMap<>();
        dsl.select(CAMPAIGN_ID, STATUS)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .forEach(record -> statuses.put(
                        CampaignId.of(record.get(CAMPAIGN_ID)),
                        CampaignStatus.valueOf(record.get(STATUS))
                ));
        return new PlayerCampaignStatuses(player, statuses);
    }

    @Override
    public Collection<CampaignId> getCampaignIdsWithStatus(UUID player, CampaignStatus status) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Set.of();
        }

        return fetchCampaignIds(dsl.select(CAMPAIGN_ID)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(STATUS.eq(status.name())));
    }

    @Override
    public void saveTrackedCampaign(UUID playerId, Optional<CampaignId> campaignId) {
        OptionalLong internalPlayerId = playerRepository.findId(playerId);
        if (internalPlayerId.isEmpty()) {
            return;
        }

        if (campaignId.isEmpty()) {
            dsl.deleteFrom(PLAYER_TRACKED_CAMPAIGN)
                    .where(PLAYER_ID.eq(internalPlayerId.getAsLong()))
                    .execute();
            return;
        }

        dsl.insertInto(PLAYER_TRACKED_CAMPAIGN, PLAYER_ID, CAMPAIGN_ID)
                .values(internalPlayerId.getAsLong(), campaignId.orElseThrow().value())
                .onConflict(PLAYER_ID)
                .doUpdate()
                .set(CAMPAIGN_ID, campaignId.orElseThrow().value())
                .execute();
    }

    @Override
    public Optional<CampaignId> getTrackedCampaignId(UUID playerId) {
        OptionalLong internalPlayerId = playerRepository.findId(playerId);
        if (internalPlayerId.isEmpty()) {
            return Optional.empty();
        }

        String campaignId = dsl.select(CAMPAIGN_ID)
                .from(PLAYER_TRACKED_CAMPAIGN)
                .where(PLAYER_ID.eq(internalPlayerId.getAsLong()))
                .fetchOne(CAMPAIGN_ID);
        return Optional.ofNullable(campaignId).map(CampaignId::of);
    }

    /** Reads a single text column of campaign ids into typed identifiers. */
    private Set<CampaignId> fetchCampaignIds(SelectConditionStep<Record1<String>> query) {
        return query.fetch(CAMPAIGN_ID).stream()
                .map(CampaignId::of)
                .collect(Collectors.toSet());
    }

    @Override
    public void clearAllCampaignStatuses() {
        dsl.deleteFrom(PLAYER_CAMPAIGNS).execute();
    }
}
