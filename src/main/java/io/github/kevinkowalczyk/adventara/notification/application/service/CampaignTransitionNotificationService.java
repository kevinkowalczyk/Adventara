package io.github.kevinkowalczyk.adventara.notification.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.CampaignNotificationScheduler;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.GuidanceNotificationOutput;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.CampaignTransitionRecorder;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition.Kind;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Coalesces transition facts and prepares one current guidance hint after lifecycle processing. */
@Service
@Slf4j
public class CampaignTransitionNotificationService implements CampaignTransitionRecorder {

    private static final String FALLBACK_GUIDANCE =
            "Open Campaigns or your Quest Journal to see what you can do next.";
    private static final Duration COALESCING_DELAY = Duration.ofMillis(50);
    private final CampaignNotificationScheduler scheduler;
    private final PlayerDataReadinessQuery readinessQuery;
    private final CampaignGuidanceQuery guidanceQuery;
    private final CampaignRepository campaignRepository;
    private final QuestCatalogQuery questCatalog;
    private final NotificationFactory notificationFactory;
    private final GuidanceNotificationOutput output;
    private final Map<UUID, LoginSession> sessions = new ConcurrentHashMap<>();
    private volatile boolean stopped;

    public CampaignTransitionNotificationService(
            CampaignNotificationScheduler scheduler,
            PlayerDataReadinessQuery readinessQuery,
            CampaignGuidanceQuery guidanceQuery,
            CampaignRepository campaignRepository,
            QuestCatalogQuery questCatalog,
            NotificationFactory notificationFactory,
            GuidanceNotificationOutput output
    ) {
        this.scheduler = Objects.requireNonNull(scheduler);
        this.readinessQuery = Objects.requireNonNull(readinessQuery);
        this.guidanceQuery = Objects.requireNonNull(guidanceQuery);
        this.campaignRepository = Objects.requireNonNull(campaignRepository);
        this.questCatalog = Objects.requireNonNull(questCatalog);
        this.notificationFactory = Objects.requireNonNull(notificationFactory);
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void record(UUID playerId, CampaignTransition transition) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(transition, "transition");
        if (stopped) {
            return;
        }
        PlayerDataReadiness readiness = readinessQuery.getReadiness(playerId);
        if (readiness.state() != PlayerDataReadinessState.READY) {
            return;
        }
        LoginSession session = sessions.compute(playerId, (ignored, current) ->
                current == null || current.generation < readiness.generation()
                        ? new LoginSession(readiness.generation()) : current);
        if (session.generation != readiness.generation()) {
            return;
        }
        if (stopped) {
            clearSession(playerId, session);
            return;
        }
        boolean schedule;
        synchronized (session) {
            if (sessions.get(playerId) != session) {
                return;
            }
            session.pending.add(transition);
            schedule = !session.scheduled;
            session.scheduled = true;
        }
        if (schedule) {
            schedule(playerId, session);
        }
    }

    @Override
    public void logout(UUID playerId) {
        LoginSession session = sessions.remove(Objects.requireNonNull(playerId, "playerId"));
        if (session != null) {
            TaskHandle delayHandle;
            synchronized (session) {
                session.pending.clear();
                delayHandle = session.delayHandle;
                session.delayHandle = null;
            }
            cancel(delayHandle);
        }
    }

    @PreDestroy
    public void stop() {
        stopped = true;
        sessions.keySet().forEach(this::logout);
    }

    /** Starts a cancellable batch delay without invoking scheduler operations under a lock. */
    private void schedule(UUID playerId, LoginSession session) {
        long batch;
        synchronized (session) {
            if (sessions.get(playerId) != session || stopped) {
                return;
            }
            batch = ++session.batchVersion;
        }
        TaskHandle delayHandle;
        try {
            delayHandle = scheduler.defer(playerId, COALESCING_DELAY,
                    () -> dispatch(playerId, session, batch),
                    () -> clearSession(playerId, session));
        } catch (RuntimeException exception) {
            log.warn("Cannot schedule campaign feedback for {}", playerId, exception);
            clearSession(playerId, session);
            return;
        }
        boolean stale;
        synchronized (session) {
            stale = sessions.get(playerId) != session || session.batchVersion != batch
                    || session.dispatchedVersion == batch;
            if (!stale) {
                session.delayHandle = delayHandle;
            }
        }
        if (stale) {
            cancel(delayHandle);
        }
    }

    /** Moves a delayed batch to the owning player context and rejects obsolete callbacks. */
    private void dispatch(UUID playerId, LoginSession session, long batch) {
        synchronized (session) {
            if (sessions.get(playerId) != session || session.batchVersion != batch
                    || session.dispatchedVersion == batch) {
                return;
            }
            session.dispatchedVersion = batch;
            session.delayHandle = null;
        }
        process(playerId, session);
    }

    /** Invalidates only this login session and cancels its pending delay outside the monitor. */
    private void clearSession(UUID playerId, LoginSession session) {
        TaskHandle delayHandle;
        synchronized (session) {
            session.pending.clear();
            session.scheduled = false;
            delayHandle = session.delayHandle;
            session.delayHandle = null;
        }
        sessions.remove(playerId, session);
        cancel(delayHandle);
    }

    /** Cancels delayed work; identity checks still protect against an uncancellable callback. */
    private void cancel(TaskHandle handle) {
        if (handle != null) {
            try {
                handle.cancel();
            } catch (RuntimeException exception) {
                log.warn("Cannot cancel campaign feedback delay", exception);
            }
        }
    }

    /** Keeps the batch in flight until output finishes, including exceptional processing. */
    private void process(UUID playerId, LoginSession session) {
        List<CampaignTransition> transitions;
        synchronized (session) {
            if (sessions.get(playerId) != session) {
                return;
            }
            transitions = List.copyOf(session.pending);
            session.pending.clear();
        }
        try {
            if (!transitions.isEmpty() && isCurrent(playerId, session)) {
                prepareAndDeliver(playerId, session, transitions);
            }
        } catch (RuntimeException exception) {
            // A failed batch is not retried: previously accepted notices could otherwise duplicate.
            log.warn("Cannot prepare campaign feedback for {}", playerId, exception);
        } finally {
            finishBatch(playerId, session);
        }
    }

    /** Queries settled guidance, postponing output if another lifecycle fact arrives mid-query. */
    private void prepareAndDeliver(UUID playerId, LoginSession session,
                                   List<CampaignTransition> transitions) {
        CampaignGuidance guidance = guidanceQuery.getGuidance(playerId);
        if (!isUsable(guidance.state()) || guidance.generation() != session.generation
                || !isCurrent(playerId, session)) {
            clearSession(playerId, session);
            return;
        }
        synchronized (session) {
            if (sessions.get(playerId) != session) {
                return;
            }
            if (!session.pending.isEmpty()) {
                session.pending.addAll(0, transitions);
                return;
            }
        }
        List<CampaignTransition> coalesced = coalesce(transitions);
        if (coalesced.isEmpty()) {
            return;
        }
        CampaignTransition foreground = coalesced.getFirst();
        String hint = guidanceFor(foreground, guidance);
        boolean includeGuidance;
        synchronized (session) {
            includeGuidance = !session.submittedGuidance.contains(hint);
        }
        for (CampaignTransition transition : coalesced) {
            if (!isCurrent(playerId, session)) {
                return;
            }
            boolean guidedNotice = transition == foreground && includeGuidance;
            try {
                Notification notification = guidedNotice ? guided(transition, hint) : base(transition);
                output.enqueue(playerId, notification);
                if (guidedNotice) {
                    synchronized (session) {
                        session.submittedGuidance.add(hint);
                    }
                }
            } catch (RuntimeException exception) {
                log.warn("Cannot enqueue campaign feedback {} for {}",
                        transition.kind(), playerId, exception);
            }
        }
    }

    /** Rejects old login generations immediately before each independent queue submission. */
    private boolean isCurrent(UUID playerId, LoginSession session) {
        if (stopped || sessions.get(playerId) != session) {
            return false;
        }
        PlayerDataReadiness readiness = readinessQuery.getReadiness(playerId);
        return readiness.state() == PlayerDataReadinessState.READY
                && readiness.generation() == session.generation;
    }

    /** Releases in-flight ownership and schedules facts received during preparation or output. */
    private void finishBatch(UUID playerId, LoginSession session) {
        boolean schedule;
        synchronized (session) {
            if (sessions.get(playerId) != session) {
                return;
            }
            schedule = !session.pending.isEmpty();
            session.scheduled = schedule;
        }
        if (schedule) {
            schedule(playerId, session);
        }
    }

    /** Keeps the strongest notice for the same subject while retaining unrelated transitions. */
    private List<CampaignTransition> coalesce(List<CampaignTransition> transitions) {
        Map<String, CampaignTransition> strongestBySubject = new LinkedHashMap<>();
        for (CampaignTransition transition : transitions) {
            String key = subjectType(transition.kind()) + ":" + transition.subjectId();
            CampaignTransition previous = strongestBySubject.get(key);
            if (previous == null || subjectPriority(transition.kind())
                    < subjectPriority(previous.kind())) {
                strongestBySubject.put(key, transition);
            }
        }

        List<CampaignTransition> completedCampaigns = strongestBySubject.values().stream()
                .filter(transition -> transition.kind() == Kind.CAMPAIGN_COMPLETED)
                .toList();
        for (CampaignTransition completedCampaign : completedCampaigns) {
            QuestId finalQuest = campaignRepository.findById(CampaignId.of(completedCampaign.subjectId()))
                    .map(Campaign::getCompletion)
                    .map(completion -> completion.getFinalQuest()).orElse(null);
            if (finalQuest != null) {
                strongestBySubject.computeIfPresent("quest:" + finalQuest, (key, transition) ->
                        transition.kind() == Kind.QUEST_COMPLETED ? null : transition);
            }
        }
        List<CampaignTransition> result = new ArrayList<>(strongestBySubject.values());
        result.sort(Comparator.comparingInt(transition -> foregroundPriority(transition.kind())));
        return List.copyOf(result);
    }

    /** Builds one concise next-step hint, with a combined finale message where appropriate. */
    private String guidanceFor(CampaignTransition foreground, CampaignGuidance guidance) {
        if (foreground.kind() == Kind.CAMPAIGN_COMPLETED) {
            String campaign = campaignName(CampaignId.of(foreground.subjectId()));
            QuestId finalQuestId = campaignRepository.findById(CampaignId.of(foreground.subjectId()))
                    .map(Campaign::getCompletion)
                    .map(completion -> completion.getFinalQuest()).orElse(null);
            String quest = finalQuestId == null ? "The final quest" : questName(finalQuestId.value());
            return quest + " and the " + campaign
                    + " campaign are complete. Open Campaigns to choose your next adventure.";
        }
        if (foreground.kind() == Kind.QUEST_READY) {
            return "Open your Quest Journal and complete the quest to claim your rewards.";
        }
        return guidance.highlightedStep().map(step -> conciseStep(step.action(),
                        step.questName(), step.contact().map(contact -> contact.displayName())
                                .orElse("")))
                .orElse(FALLBACK_GUIDANCE);
    }

    /** Turns an actionable guidance step into player-facing instructions. */
    private String conciseStep(CampaignGuidanceAction action,
                               String questName, String contactName) {
        String quest = "\"" + questName + "\"";
        return switch (action) {
            case CLAIM_REWARD -> "Open your Quest Journal and claim the rewards for " + quest + ".";
            case TRACK_OBJECTIVES -> "Continue " + quest + " in your Quest Journal.";
            case ACCEPT_FROM_JOURNAL -> "Accept " + quest + " in your Quest Journal.";
            case UNLOCK_AT_NPC, ACCEPT_AT_NPC -> "Talk to " + contactName + " to accept " + quest + ".";
            case ACCEPT_IN_DIALOGUE -> "Talk to " + contactName + " to accept " + quest + ".";
        };
    }

    /** Preserves the configured title and adds one separately rendered guidance line. */
    private Notification guided(CampaignTransition transition, String hint) {
        String subject = isCampaign(transition.kind())
                ? campaignName(CampaignId.of(transition.subjectId())) : questName(transition.subjectId());
        return notificationFactory.guidedTitle(notificationKey(transition.kind()),
                subjectType(transition.kind()), subject, hint, priority(transition.kind()));
    }

    /** Preserves ordinary transition feedback when its hint is already known. */
    private Notification base(CampaignTransition transition) {
        String subject = isCampaign(transition.kind())
                ? campaignName(CampaignId.of(transition.subjectId())) : questName(transition.subjectId());
        return switch (transition.kind()) {
            case CAMPAIGN_ACTIVATED -> notificationFactory.campaignActivated(subject);
            case CAMPAIGN_COMPLETED -> notificationFactory.campaignCompleted(subject);
            case CAMPAIGN_AVAILABLE -> notificationFactory.campaignAvailable(subject);
            case TRACKING_CHANGED -> notificationFactory.campaignTrackingChanged(subject);
            case QUEST_READY -> notificationFactory.questReady(subject);
            case QUEST_COMPLETED -> notificationFactory.questCompleted(subject);
            case QUEST_UNLOCKED -> notificationFactory.questUnlocked(subject);
            case QUEST_ACTIVATED -> notificationFactory.questActivate(subject);
        };
    }

    /** Resolves a display name, retaining the identifier if the definition disappeared. */
    private String questName(String questId) {
        return questCatalog.getQuest(QuestId.of(questId))
                .map(quest -> quest.name())
                .orElse(questId);
    }

    /** Resolves a configured campaign name with a readable identifier fallback. */
    private String campaignName(CampaignId campaignId) {
        return campaignRepository.findById(campaignId)
                .map(Campaign::getName)
                .filter(name -> !name.isBlank())
                .orElse(campaignId.value());
    }

    /** Excludes guidance snapshots whose player data cannot yet be trusted. */
    private boolean isUsable(CampaignGuidanceState state) {
        return state != CampaignGuidanceState.LOADING
                && state != CampaignGuidanceState.FAILED
                && state != CampaignGuidanceState.UNAVAILABLE;
    }

    /** Distinguishes campaign subjects from quest subjects for lookup and formatting. */
    private boolean isCampaign(Kind kind) {
        return switch (kind) {
            case CAMPAIGN_COMPLETED, CAMPAIGN_ACTIVATED, TRACKING_CHANGED, CAMPAIGN_AVAILABLE -> true;
            case QUEST_READY, QUEST_COMPLETED, QUEST_UNLOCKED, QUEST_ACTIVATED -> false;
        };
    }

    /** Separates campaign and quest identifiers when merging notifications. */
    private String subjectType(Kind kind) {
        return isCampaign(kind) ? "campaign" : "quest";
    }

    /** Chooses the transition that receives the single foreground hint. */
    private int foregroundPriority(Kind kind) {
        return switch (kind) {
            case CAMPAIGN_COMPLETED -> 0;
            case QUEST_READY, QUEST_COMPLETED -> 1;
            case CAMPAIGN_ACTIVATED, TRACKING_CHANGED -> 2;
            case CAMPAIGN_AVAILABLE, QUEST_UNLOCKED, QUEST_ACTIVATED -> 3;
        };
    }

    /** Keeps the most advanced transition for each individual subject. */
    private int subjectPriority(Kind kind) {
        return switch (kind) {
            case CAMPAIGN_COMPLETED, QUEST_COMPLETED -> 0;
            case CAMPAIGN_ACTIVATED, TRACKING_CHANGED, QUEST_READY -> 1;
            case CAMPAIGN_AVAILABLE, QUEST_ACTIVATED -> 2;
            case QUEST_UNLOCKED -> 3;
        };
    }

    /** Retains the existing notification queue priorities. */
    private NotificationPriority priority(Kind kind) {
        return switch (kind) {
            case CAMPAIGN_COMPLETED, QUEST_READY, QUEST_COMPLETED -> NotificationPriority.HIGH;
            case CAMPAIGN_ACTIVATED, TRACKING_CHANGED, CAMPAIGN_AVAILABLE, QUEST_UNLOCKED,
                    QUEST_ACTIVATED -> NotificationPriority.NORMAL;
        };
    }

    /** Selects the existing configured message template for each transition. */
    private String notificationKey(Kind kind) {
        return switch (kind) {
            case CAMPAIGN_COMPLETED -> "campaign-completed";
            case CAMPAIGN_ACTIVATED -> "campaign-activated";
            case TRACKING_CHANGED -> "campaign-tracking-changed";
            case CAMPAIGN_AVAILABLE -> "campaign-available";
            case QUEST_READY -> "quest-ready";
            case QUEST_COMPLETED -> "quest-completed";
            case QUEST_UNLOCKED -> "quest-unlocked";
            case QUEST_ACTIVATED -> "quest-activate";
        };
    }

    private static final class LoginSession {
        private final long generation;
        private final List<CampaignTransition> pending = new ArrayList<>();
        private final Set<String> submittedGuidance = new HashSet<>();
        private boolean scheduled;
        private TaskHandle delayHandle;
        private long batchVersion;
        private long dispatchedVersion;

        private LoginSession(long generation) {
            this.generation = generation;
        }
    }
}
