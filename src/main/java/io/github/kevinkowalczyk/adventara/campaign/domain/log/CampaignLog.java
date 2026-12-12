package io.github.kevinkowalczyk.adventara.campaign.domain.log;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignActivatedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignUntrackedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.domain.service.CampaignRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * The campaign statuses and tracked campaign of one player, with their lifecycle rules.
 *
 * <p>Lifecycle: {@code LOCKED -> AVAILABLE -> IN_PROGRESS -> COMPLETED}, one step at a time, with no
 * backward moves. Several campaigns may be in progress, but at most one is tracked, and only an
 * {@code IN_PROGRESS} campaign can be tracked. Each change method returns {@code false} when the
 * campaign is unknown or the change does not apply; then nothing changes and no event is recorded.
 * A successful change records its event in pending order.</p>
 *
 * <p>Threading: transitions of one player are serialized on that player's execution context, so they
 * never overlap. Every public method is synchronized, so readers on other threads see a consistent log,
 * but the lock does not cover event extraction. After a transition the caller marks the player dirty,
 * calls {@link #pullEvents()}, and publishes the events outside the lock, before the next transition of
 * the same player starts.</p>
 *
 * <p>The log knows no catalog. Methods that need campaign definitions take them as parameters, so the
 * requirement check is the only rule that depends on the definitions. Queries return copies.</p>
 */
public final class CampaignLog {

    private final UUID player;
    private final Map<CampaignId, CampaignStatus> statuses;
    private final List<DomainEvent> pendingEvents = new ArrayList<>();
    private CampaignId trackedCampaign;

    private CampaignLog(UUID player, Map<CampaignId, CampaignStatus> statuses, CampaignId trackedCampaign) {
        this.player = Objects.requireNonNull(player, "player");
        this.statuses = new HashMap<>(statuses);
        this.trackedCampaign = trackedCampaign;
    }

    /** @return a log without any campaign status and without a tracked campaign */
    public static CampaignLog empty(UUID player) {
        return new CampaignLog(player, Map.of(), null);
    }

    /**
     * Rebuilds a log from persisted data, without pending events. A tracked campaign that is not
     * {@code IN_PROGRESS} in the persisted statuses is dropped, because only an in-progress campaign
     * can be tracked. The stored tracking of such a campaign is therefore not restored.
     *
     * @param statuses persisted statuses of the player
     * @param tracked persisted tracked campaign, empty when none is stored
     */
    public static CampaignLog restore(PlayerCampaignStatuses statuses, Optional<CampaignId> tracked) {
        Objects.requireNonNull(statuses, "statuses");
        Objects.requireNonNull(tracked, "tracked");
        CampaignId trackedCampaign = tracked
                .filter(campaignId -> statuses.statusOf(campaignId).filter(CampaignStatus.IN_PROGRESS::equals).isPresent())
                .orElse(null);
        return new CampaignLog(statuses.player(), statuses.statuses(), trackedCampaign);
    }

    public UUID player() {
        return player;
    }

    /** @return the status of the campaign, empty when the player has no status for it */
    public synchronized Optional<CampaignStatus> statusOf(CampaignId campaignId) {
        return Optional.ofNullable(statuses.get(Objects.requireNonNull(campaignId, "campaignId")));
    }

    /** @return the campaigns currently holding the given status, in identifier order */
    public synchronized Set<CampaignId> campaignsWithStatus(CampaignStatus status) {
        Objects.requireNonNull(status, "status");
        Set<CampaignId> matching = new TreeSet<>();
        statuses.forEach((campaignId, current) -> {
            if (current == status) {
                matching.add(campaignId);
            }
        });
        return Collections.unmodifiableSet(matching);
    }

    /** @return the campaign the player tracks, empty when none is tracked */
    public synchronized Optional<CampaignId> trackedCampaign() {
        return Optional.ofNullable(trackedCampaign);
    }

    /** @return an immutable copy of all statuses of the player */
    public synchronized PlayerCampaignStatuses statuses() {
        return new PlayerCampaignStatuses(player, statuses);
    }

    /** @return statuses and tracked campaign of the player taken together, for persistence */
    public synchronized CampaignLogSnapshot snapshot() {
        return new CampaignLogSnapshot(statuses(), trackedCampaign());
    }

    /**
     * AVAILABLE -> IN_PROGRESS, and the campaign becomes the tracked one. The tracking is set before the
     * event is published, and it replaces any campaign tracked before, without a tracking event.
     */
    public synchronized boolean activate(CampaignId campaignId) {
        if (statuses.get(Objects.requireNonNull(campaignId, "campaignId")) != CampaignStatus.AVAILABLE) {
            return false;
        }

        statuses.put(campaignId, CampaignStatus.IN_PROGRESS);
        trackedCampaign = campaignId;
        pendingEvents.add(new CampaignActivatedEvent(player, campaignId));
        return true;
    }

    /**
     * IN_PROGRESS -> COMPLETED. A campaign that was tracked stops being tracked, before the event is
     * recorded. Clearing it records no untracking event, because completion is the event that explains it.
     */
    public synchronized boolean complete(CampaignId campaignId) {
        if (statuses.get(Objects.requireNonNull(campaignId, "campaignId")) != CampaignStatus.IN_PROGRESS) {
            return false;
        }

        statuses.put(campaignId, CampaignStatus.COMPLETED);
        if (campaignId.equals(trackedCampaign)) {
            trackedCampaign = null;
        }
        pendingEvents.add(new CampaignCompletedEvent(player, campaignId));
        return true;
    }

    /**
     * Pure query: the given campaigns that are {@code LOCKED} here and whose requirements are met by the
     * current statuses. Nothing changes and no event is recorded. All requirements are evaluated before
     * the result is returned, so an exception from the evaluator leaves the log untouched. The caller
     * applies the result with {@link #unlock(CampaignId)}, one campaign at a time.
     *
     * @param definitions definitions of the campaigns that may unlock; campaigns that are not locked here are ignored
     * @return the eligible campaigns, in the order given
     */
    public synchronized List<CampaignId> eligibleForUnlock(Collection<Campaign> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        List<CampaignId> eligible = new ArrayList<>();
        for (Campaign campaign : definitions) {
            CampaignId campaignId = Objects.requireNonNull(campaign.getId(), "campaign id");
            if (statuses.get(campaignId) == CampaignStatus.LOCKED
                    && CampaignRequirementEvaluator.areMet(campaign, statuses)) {
                eligible.add(campaignId);
            }
        }
        return List.copyOf(eligible);
    }

    /**
     * LOCKED -> AVAILABLE. Returns {@code false}, with no change and no event, when the campaign is unknown
     * or not locked.
     */
    public synchronized boolean unlock(CampaignId campaignId) {
        if (statuses.get(Objects.requireNonNull(campaignId, "campaignId")) != CampaignStatus.LOCKED) {
            return false;
        }

        statuses.put(campaignId, CampaignStatus.AVAILABLE);
        pendingEvents.add(new CampaignAvailableEvent(player, campaignId));
        return true;
    }

    /**
     * Selects an in-progress campaign for tracking. Only an {@code IN_PROGRESS} campaign that is not already
     * tracked changes the selection, and the event carries the campaign tracked before.
     */
    public synchronized boolean track(CampaignId campaignId) {
        Objects.requireNonNull(campaignId, "campaignId");
        if (statuses.get(campaignId) != CampaignStatus.IN_PROGRESS || campaignId.equals(trackedCampaign)) {
            return false;
        }

        CampaignId previous = trackedCampaign;
        trackedCampaign = campaignId;
        pendingEvents.add(new CampaignTrackingChangedEvent(player, Optional.ofNullable(previous), campaignId));
        return true;
    }

    /** Clears the tracking of the given campaign. Another tracked campaign, or none, is left unchanged. */
    public synchronized boolean untrack(CampaignId campaignId) {
        if (!Objects.requireNonNull(campaignId, "campaignId").equals(trackedCampaign)) {
            return false;
        }

        trackedCampaign = null;
        pendingEvents.add(new CampaignUntrackedEvent(player, campaignId));
        return true;
    }

    /**
     * Adds the campaigns the log has no status for, as {@code LOCKED}. Records no events, because
     * initialisation is not a lifecycle change.
     *
     * @return the campaigns that were added, in the order given
     */
    public synchronized List<CampaignId> addMissing(Collection<CampaignId> campaignIds) {
        List<CampaignId> added = new ArrayList<>();
        for (CampaignId campaignId : campaignIds) {
            Objects.requireNonNull(campaignId, "campaignId");
            if (!statuses.containsKey(campaignId)) {
                statuses.put(campaignId, CampaignStatus.LOCKED);
                added.add(campaignId);
            }
        }
        return List.copyOf(added);
    }

    /** @return the events recorded since the last call, in order, and clears them from the log */
    public synchronized List<DomainEvent> pullEvents() {
        List<DomainEvent> events = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return events;
    }
}
