package de.htwsaar.stl.questplugin.campaign.infrastructure.database;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Query;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;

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
    public void savePlayer(UUID player, Map<String, CampaignStatus> statuses) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty() || statuses.isEmpty()) {
            return;
        }

        List<Query> updates = new ArrayList<>(statuses.size());
        for (Map.Entry<String, CampaignStatus> entry : statuses.entrySet()) {
            updates.add(dsl.update(PLAYER_CAMPAIGNS)
                    .set(STATUS, entry.getValue().name())
                    .where(PLAYER_ID.eq(playerId.getAsLong()))
                    .and(CAMPAIGN_ID.eq(entry.getKey())));
        }

        dsl.batch(updates).execute();
    }

    @Override
    public Set<String> getMissingCampaignIds(UUID player, Set<String> campaignIds) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Set.copyOf(campaignIds);
        }

        Set<String> persistedCampaignIds = dsl.select(CAMPAIGN_ID)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .fetchSet(CAMPAIGN_ID);

        Set<String> missingCampaignIds = new LinkedHashSet<>(campaignIds);
        missingCampaignIds.removeAll(persistedCampaignIds);
        return Set.copyOf(missingCampaignIds);
    }

    @Override
    public void insertCampaignStatuses(UUID player, Collection<String> campaignIds) {
        if (campaignIds.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        List<Query> inserts = new ArrayList<>(campaignIds.size());

        for (String campaignId : campaignIds) {
            inserts.add(dsl.insertInto(PLAYER_CAMPAIGNS, PLAYER_ID, CAMPAIGN_ID, STATUS)
                    .values(playerId, campaignId, CampaignStatus.LOCKED.name())
                    .onConflict(PLAYER_ID, CAMPAIGN_ID)
                    .doNothing());
        }

        dsl.batch(inserts).execute();
    }

    @Override
    public Optional<CampaignStatus> getCampaignStatus(UUID player, String campaignId) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Optional.empty();
        }

        String status = dsl.select(STATUS)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(CAMPAIGN_ID.eq(campaignId))
                .fetchOne(STATUS);

        return Optional.ofNullable(status).map(CampaignStatus::valueOf);
    }

    @Override
    public void setCampaignStatus(UUID player, String campaignId, CampaignStatus status) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return;
        }

        dsl.update(PLAYER_CAMPAIGNS)
                .set(STATUS, status.name())
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(CAMPAIGN_ID.eq(campaignId))
                .execute();
    }

    @Override
    public Map<String, CampaignStatus> getCampaignStatuses(UUID player) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Map.of();
        }

        Map<String, CampaignStatus> statuses = new LinkedHashMap<>();
        dsl.select(CAMPAIGN_ID, STATUS)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .forEach(record -> statuses.put(
                        record.get(CAMPAIGN_ID),
                        CampaignStatus.valueOf(record.get(STATUS))
                ));
        return Map.copyOf(statuses);
    }

    @Override
    public Set<String> getCampaignsWithStatus(UUID player, CampaignStatus status) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Set.of();
        }

        return dsl.select(CAMPAIGN_ID)
                .from(PLAYER_CAMPAIGNS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(STATUS.eq(status.name()))
                .fetchSet(CAMPAIGN_ID);
    }

    @Override
    public void saveTrackedCampaign(UUID playerId, Optional<String> campaignId) {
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
                .values(internalPlayerId.getAsLong(), campaignId.orElseThrow())
                .onConflict(PLAYER_ID)
                .doUpdate()
                .set(CAMPAIGN_ID, campaignId.orElseThrow())
                .execute();
    }

    @Override
    public Optional<String> getTrackedCampaign(UUID playerId) {
        OptionalLong internalPlayerId = playerRepository.findId(playerId);
        if (internalPlayerId.isEmpty()) {
            return Optional.empty();
        }

        return Optional.ofNullable(dsl.select(CAMPAIGN_ID)
                .from(PLAYER_TRACKED_CAMPAIGN)
                .where(PLAYER_ID.eq(internalPlayerId.getAsLong()))
                .fetchOne(CAMPAIGN_ID));
    }

    @Override
    public void clearAllCampaignStatuses() {
        dsl.deleteFrom(PLAYER_CAMPAIGNS).execute();
    }
}
