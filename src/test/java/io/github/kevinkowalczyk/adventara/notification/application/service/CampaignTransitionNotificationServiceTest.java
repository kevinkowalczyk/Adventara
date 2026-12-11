package io.github.kevinkowalczyk.adventara.notification.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition.Kind;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.CampaignNotificationScheduler;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.GuidanceNotificationOutput;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignTransitionNotificationServiceTest {

    private static final UUID PLAYER = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");
    private static final String CAMPAIGN_ID = "ashwood_alarm";
    private final Queue<Runnable> scheduledTasks = new ArrayDeque<>();
    private final CampaignRepository campaignRepository = mock(CampaignRepository.class);
    private final CampaignGuidanceQuery guidanceQuery = mock(CampaignGuidanceQuery.class);
    private final PlayerDataReadinessQuery readinessQuery = mock(PlayerDataReadinessQuery.class);
    private final QuestCatalogQuery questService = mock(QuestCatalogQuery.class);
    private final NotificationFactory notificationFactory = mock(NotificationFactory.class);
    private final GuidanceNotificationOutput output = mock(GuidanceNotificationOutput.class);
    private final Notification notification = new Notification.ConfiguredTitle(
            "fixture", "subject", "Fixture", NotificationPriority.HIGH);
    private CampaignTransitionNotificationService coordinator;

    @BeforeEach
    void setUp() {
        coordinator = new CampaignTransitionNotificationService(
                new QueuedPlayerScheduler(scheduledTasks), readinessQuery, guidanceQuery,
                campaignRepository, questService, notificationFactory, output);
        when(readinessQuery.getReadiness(PLAYER)).thenReturn(
                new PlayerDataReadiness(3, PlayerDataReadinessState.READY));
        when(guidanceQuery.getGuidance(PLAYER)).thenReturn(guidance(
                3, CampaignGuidanceState.NO_STEPS));
        when(campaignRepository.findById(CampaignId.of(CAMPAIGN_ID))).thenReturn(Optional.empty());
    }

    @Nested
    class CompletionNotices {

        @Test
        void producesOneCombinedCompletionNotice() {
            // Arrange
            Campaign campaign = new Campaign();
            campaign.setId(CampaignId.of(CAMPAIGN_ID));
            campaign.setName("Ashwood Alarm");
            Completion completion = new Completion();
            completion.setFinalQuest(QuestId.of("last_watch"));
            campaign.setCompletion(completion);
            when(campaignRepository.findById(CampaignId.of(CAMPAIGN_ID))).thenReturn(Optional.of(campaign));
            Quest finalQuest = Quest.builder()
                    .id(QuestId.of("last_watch"))
                    .name("The Last Watch")
                    .build();
            when(questService.getQuest(QuestId.of("last_watch"))).thenReturn(Optional.of(finalQuest));
            String hint = "The Last Watch and the Ashwood Alarm campaign are complete. "
                    + "Open Campaigns to choose your next adventure.";
            Notification.GuidedTitle expected = new Notification.GuidedTitle(
                    "campaign-completed", "campaign", "Ashwood Alarm", hint,
                    NotificationPriority.HIGH);
            when(notificationFactory.guidedTitle("campaign-completed", "campaign", "Ashwood Alarm",
                    hint, NotificationPriority.HIGH)).thenReturn(expected);

            // Act
            coordinator.record(PLAYER, new CampaignTransition(Kind.QUEST_COMPLETED, "last_watch"));
            coordinator.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_COMPLETED, CAMPAIGN_ID));
            flushOneTask();

            // Assert
            verify(output).enqueue(PLAYER, expected);
            verify(notificationFactory, never()).questCompleted("The Last Watch");
        }

        @Test
        void keepsCompletionInEitherEventOrder() {
            // Arrange
            List<List<Kind>> eventOrders = List.of(
                    List.of(Kind.QUEST_READY, Kind.QUEST_COMPLETED),
                    List.of(Kind.QUEST_COMPLETED, Kind.QUEST_READY));

            for (List<Kind> eventOrder : eventOrders) {
                Queue<Runnable> tasks = new ArrayDeque<>();
                RecordingOutput recordingOutput = new RecordingOutput();
                CampaignTransitionNotificationService subject = coordinator(
                        tasks, new NotificationFactory(), recordingOutput);
                when(questService.getQuest(QuestId.of("shared_quest"))).thenReturn(Optional.of(
                        quest("shared_quest", "Shared Quest")));

                // Act
                eventOrder.forEach(kind -> subject.record(PLAYER,
                        new CampaignTransition(kind, "shared_quest")));
                flushOneTask(tasks);

                // Assert
                assertThat(recordingOutput.notifications).hasSize(1);
                assertThat(recordingOutput.notifications.getFirst())
                        .isInstanceOf(Notification.GuidedTitle.class)
                        .extracting(item -> ((Notification.GuidedTitle) item).key())
                        .isEqualTo("quest-completed");
            }
        }
    }

    @Nested
    class Hints {

        @Test
        void unrelatedTransitionsRemainAndReceiveOnlyOneGuidanceHint() {
            // Arrange
            Quest first = quest("first", "First Quest");
            Quest second = quest("second", "Second Quest");
            when(questService.getQuest(QuestId.of("first"))).thenReturn(Optional.of(first));
            when(questService.getQuest(QuestId.of("second"))).thenReturn(Optional.of(second));
            Notification secondNotice = new Notification.ConfiguredTitle(
                    "second", "quest", "Second Quest", NotificationPriority.HIGH);
            String hint = "Open your Quest Journal and complete the quest to claim your rewards.";
            when(notificationFactory.guidedTitle("quest-ready", "quest", "Second Quest", hint,
                    NotificationPriority.HIGH)).thenReturn(secondNotice);
            when(notificationFactory.questActivate("First Quest")).thenReturn(notification);

            // Act
            coordinator.record(PLAYER, new CampaignTransition(Kind.QUEST_ACTIVATED, "first"));
            coordinator.record(PLAYER, new CampaignTransition(Kind.QUEST_READY, "second"));
            flushOneTask();

            // Assert
            verify(output).enqueue(PLAYER, notification);
            verify(output).enqueue(PLAYER, secondNotice);
        }

        @Test
        void suppressOnlyTheHintAndKeepTheBaseTransitionWhenGuidanceIsRepeated() {
            // Arrange
            when(notificationFactory.campaignActivated(CAMPAIGN_ID)).thenReturn(notification);
            when(notificationFactory.guidedTitle("campaign-activated", "campaign", CAMPAIGN_ID,
                    "Open Campaigns or your Quest Journal to see what you can do next.",
                    NotificationPriority.NORMAL)).thenReturn(notification);

            // Act
            coordinator.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            flushOneTask();
            coordinator.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            flushOneTask();

            // Assert
            verify(notificationFactory).guidedTitle("campaign-activated", "campaign", CAMPAIGN_ID,
                    "Open Campaigns or your Quest Journal to see what you can do next.",
                    NotificationPriority.NORMAL);
            verify(notificationFactory).campaignActivated(CAMPAIGN_ID);
            verify(output, org.mockito.Mockito.times(2)).enqueue(PLAYER, notification);
        }

        @Test
        void allowsTheNextTransitionToSucceedAfterAGuidanceQueryFailure() {
            // Arrange
            Queue<Runnable> tasks = new ArrayDeque<>();
            RecordingOutput recordingOutput = new RecordingOutput();
            CampaignTransitionNotificationService subject = coordinator(
                    tasks, new NotificationFactory(), recordingOutput);
            when(guidanceQuery.getGuidance(PLAYER))
                    .thenThrow(new IllegalStateException("temporary query failure"))
                    .thenReturn(guidance(3, CampaignGuidanceState.NO_STEPS));

            // Act
            subject.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            flushOneTask(tasks);
            subject.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            flushOneTask(tasks);

            // Assert
            assertThat(recordingOutput.notifications).hasSize(1);
            assertThat(recordingOutput.notifications.getFirst())
                    .isInstanceOf(Notification.GuidedTitle.class);
        }

        @Test
        void postponesTheWholeBatchUntilNextPassWhenATransitionArrivesDuringGuidanceQuery() {
            // Arrange
            Queue<Runnable> tasks = new ArrayDeque<>();
            RecordingOutput recordingOutput = new RecordingOutput();
            CampaignTransitionNotificationService subject = coordinator(
                    tasks, new NotificationFactory(), recordingOutput);
            AtomicReference<CampaignTransitionNotificationService> subjectRef =
                    new AtomicReference<>(subject);
            AtomicReference<Boolean> injected = new AtomicReference<>(false);
            doAnswer(invocation -> {
                if (!injected.getAndSet(true)) {
                    subjectRef.get().record(PLAYER,
                            new CampaignTransition(Kind.CAMPAIGN_AVAILABLE, "new_campaign"));
                }
                return guidance(3, CampaignGuidanceState.NO_STEPS);
            }).when(guidanceQuery).getGuidance(PLAYER);

            // Act
            subject.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            flushOneTask(tasks);

            // Assert: no part of the batch that was being queried has been submitted yet.
            assertThat(recordingOutput.attempts).isEmpty();
            assertThat(tasks).hasSize(1);

            // Act: the retry sees both transition facts and submits them together.
            flushOneTask(tasks);

            // Assert
            assertThat(recordingOutput.attempts).hasSize(2);
            assertThat(recordingOutput.attempts.stream().map(CampaignTransitionNotificationServiceTest.this::notificationKey))
                    .containsExactly("campaign-activated", "campaign-available");
            assertThat(recordingOutput.notifications).hasSize(2);
        }
    }

    @Nested
    class Generations {

        @Test
        void ignoreTheOldScheduledGenerationAfterLogoutAndRejoin() {
            // Arrange
            when(notificationFactory.guidedTitle("campaign-activated", "campaign", CAMPAIGN_ID,
                    "Open Campaigns or your Quest Journal to see what you can do next.",
                    NotificationPriority.NORMAL)).thenReturn(notification);

            // Act
            coordinator.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            coordinator.logout(PLAYER);
            coordinator.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            scheduledTasks.remove().run();
            flushOneTask();

            // Assert
            verify(output).enqueue(PLAYER, notification);
        }

        @Test
        void notSendAnOldTransitionHintWhenTheGenerationChangesWhileLoading() {
            // Arrange
            when(readinessQuery.getReadiness(PLAYER)).thenReturn(
                    new PlayerDataReadiness(3, PlayerDataReadinessState.READY),
                    new PlayerDataReadiness(4, PlayerDataReadinessState.READY));

            // Act
            coordinator.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));
            flushOneTask();

            // Assert
            verify(output, never()).enqueue(org.mockito.ArgumentMatchers.eq(PLAYER),
                    org.mockito.ArgumentMatchers.any());
        }

        @Test
        void stopSubmittingTheEndedBatchOnReentrantLogoutDuringOutput() {
            // Arrange
            Queue<Runnable> tasks = new ArrayDeque<>();
            RecordingOutput recordingOutput = new RecordingOutput();
            AtomicReference<CampaignTransitionNotificationService> subjectRef =
                    new AtomicReference<>();
            recordingOutput.afterFirstAttempt = ignored -> subjectRef.get().logout(PLAYER);
            CampaignTransitionNotificationService subject = coordinator(
                    tasks, new NotificationFactory(), recordingOutput);
            subjectRef.set(subject);

            // Act
            subject.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_COMPLETED, CAMPAIGN_ID));
            subject.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_AVAILABLE, "next_campaign"));
            flushOneTask(tasks);

            // Assert
            assertThat(recordingOutput.attempts).hasSize(1);
        }
    }

    @Nested
    class Readiness {

        @Test
        void dropTheEventWithoutSchedulingWhileLoading() {
            // Arrange
            when(readinessQuery.getReadiness(PLAYER)).thenReturn(
                    new PlayerDataReadiness(3, PlayerDataReadinessState.LOADING));

            // Act
            coordinator.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_ACTIVATED, CAMPAIGN_ID));

            // Assert
            assertThat(scheduledTasks).isEmpty();
        }
    }

    @Nested
    class OutputFailure {

        @Test
        void doesNotPreventSubmittingTheNextIndependentNotice() {
            // Arrange
            Queue<Runnable> tasks = new ArrayDeque<>();
            RecordingOutput recordingOutput = new RecordingOutput();
            recordingOutput.failFirst = true;
            CampaignTransitionNotificationService subject = coordinator(
                    tasks, new NotificationFactory(), recordingOutput);

            // Act
            subject.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_COMPLETED, CAMPAIGN_ID));
            subject.record(PLAYER, new CampaignTransition(Kind.CAMPAIGN_AVAILABLE, "next_campaign"));
            assertThatCode(() -> flushOneTask(tasks)).doesNotThrowAnyException();

            // Assert
            assertThat(recordingOutput.attempts).hasSize(2);
            assertThat(notificationKey(recordingOutput.attempts.get(1)))
                    .isEqualTo("campaign-available");
        }
    }

    private Quest quest(String id, String name) {
        return Quest.builder()
                .id(QuestId.of(id))
                .name(name)
                .build();
    }

    private CampaignGuidance guidance(long generation, CampaignGuidanceState state) {
        return new CampaignGuidance(generation, state, Optional.empty(), List.of());
    }

    private void flushOneTask() {
        flushOneTask(scheduledTasks);
    }

    private void flushOneTask(Queue<Runnable> tasks) {
        tasks.remove().run();
        tasks.remove().run();
    }

    private CampaignTransitionNotificationService coordinator(
            Queue<Runnable> tasks, NotificationFactory factory, GuidanceNotificationOutput sink) {
        return new CampaignTransitionNotificationService(
                new QueuedPlayerScheduler(tasks), readinessQuery, guidanceQuery,
                campaignRepository, questService, factory, sink);
    }

    private String notificationKey(Notification notice) {
        return switch (notice) {
            case Notification.ConfiguredTitle title -> title.key();
            case Notification.GuidedTitle title -> title.key();
            default -> "";
        };
    }

    private static final class RecordingOutput implements GuidanceNotificationOutput {
        private final List<Notification> attempts = new java.util.ArrayList<>();
        private final List<Notification> notifications = new java.util.ArrayList<>();
        private boolean failFirst;
        private Consumer<Notification> afterFirstAttempt;

        @Override
        public void enqueue(UUID playerId, Notification notification) {
            attempts.add(notification);
            if (attempts.size() == 1 && afterFirstAttempt != null) {
                afterFirstAttempt.accept(notification);
            }
            if (failFirst && attempts.size() == 1) {
                throw new IllegalStateException("temporary output failure");
            }
            notifications.add(notification);
        }
    }

    private record QueuedPlayerScheduler(Queue<Runnable> tasks)
            implements CampaignNotificationScheduler {
        @Override
        public TaskHandle defer(UUID playerId, Duration delay, Runnable ready, Runnable unavailable) {
            TestTaskHandle handle = new TestTaskHandle();
            tasks.add(() -> {
                if (!handle.isCancelled()) {
                    tasks.add(() -> {
                        if (!handle.isCancelled()) {
                            ready.run();
                        }
                    });
                }
            });
            return handle;
        }
    }

    private static final class TestTaskHandle implements TaskHandle {
        private boolean cancelled;

        @Override
        public void cancel() {
            cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }
}
