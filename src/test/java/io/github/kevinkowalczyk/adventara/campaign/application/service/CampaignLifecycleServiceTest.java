package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignActivatedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignUntrackedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignLogRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Exercises campaign transitions against an in-memory campaign log repository and a recorded timeline. */
class CampaignLifecycleServiceTest {

    private static final UUID PLAYER = UUID.fromString("2141f61f-fbc9-4a80-b895-377f27402540");
    private static final CampaignId CAMPAIGN = CampaignId.of("school_playtest");
    private static final CampaignId OTHER_CAMPAIGN = CampaignId.of("main_story");
    private static final CampaignId NEXT_CAMPAIGN = CampaignId.of("follow_up");
    private static final CampaignId UNTYPED_CAMPAIGN = CampaignId.of("untyped_requirement");
    private static final QuestId START_QUEST = QuestId.of("WelcomeToTheVillage");
    private static final QuestId FINAL_QUEST = QuestId.of("VillageTrial");

    /** Events and quest unlocks in the order they happened. */
    private final List<Object> timeline = new ArrayList<>();
    /** The tracked campaign as it was when each event was published, in publishing order. */
    private final List<Optional<CampaignId>> trackedWhenPublished = new ArrayList<>();
    private final InMemoryCampaignLogRepository logs = new InMemoryCampaignLogRepository();
    private final CampaignRepository campaigns = mock(CampaignRepository.class);
    private final DomainEventPublisher events = event -> {
        timeline.add(event);
        trackedWhenPublished.add(logs.trackedCampaignId(PLAYER));
    };
    private final QuestUnlockUseCase questUnlocks = new QuestUnlockUseCase() {
        @Override
        public void unlockEligible(UUID playerId) {
            timeline.add("unlock all quests");
        }

        @Override
        public void unlockEligible(UUID playerId, Collection<QuestId> questIds) {
            timeline.add("unlock " + questIds);
        }
    };
    private final CampaignLifecycleService lifecycle =
            new CampaignLifecycleService(logs, campaigns, questUnlocks, events);

    @BeforeEach
    void setUp() {
        Campaign campaign = campaign(CAMPAIGN);
        Completion completion = new Completion();
        completion.setFinalQuest(FINAL_QUEST);
        campaign.setCompletion(completion);
        Campaign next = campaign(NEXT_CAMPAIGN);
        next.setRequirements(List.of(completed(CAMPAIGN)));

        when(campaigns.findById(CAMPAIGN)).thenReturn(Optional.of(campaign));
        when(campaigns.findById(OTHER_CAMPAIGN)).thenReturn(Optional.of(campaign(OTHER_CAMPAIGN)));
        when(campaigns.findById(NEXT_CAMPAIGN)).thenReturn(Optional.of(next));
        when(campaigns.getQuestIds(CAMPAIGN)).thenReturn(List.of(START_QUEST, FINAL_QUEST));
        when(campaigns.findCampaignIdForQuest(START_QUEST)).thenReturn(Optional.of(CAMPAIGN));
        when(campaigns.findCampaignIdForQuest(FINAL_QUEST)).thenReturn(Optional.of(CAMPAIGN));
    }

    @Nested
    class Interact {

        @Test
        void startsTrackingAndPublishesBeforeUnlockingOnlyItsQuests() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.AVAILABLE);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(logs.trackedCampaignId(PLAYER)).contains(CAMPAIGN);
            assertThat(timeline).hasSize(2);
            assertThat(timeline.get(0)).isInstanceOfSatisfying(CampaignActivatedEvent.class,
                    event -> assertThat(event.getCampaignId()).isEqualTo(CAMPAIGN));
            assertThat(timeline.get(1)).isEqualTo("unlock " + List.of(START_QUEST, FINAL_QUEST));
        }

        @Test
        void tracksTheCampaignBeforePublishingItsActivation() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.AVAILABLE);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(trackedWhenPublished).containsExactly(Optional.of(CAMPAIGN));
        }

        @Test
        void replacesThePreviouslyTrackedCampaignWithoutTrackingChanged() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.AVAILABLE);
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            logs.seedTracked(PLAYER, OTHER_CAMPAIGN);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.trackedCampaignId(PLAYER)).contains(CAMPAIGN);
            assertThat(timeline).noneMatch(CampaignTrackingChangedEvent.class::isInstance);
        }

        @Test
        void keepsOtherInProgressCampaignsRunning() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.AVAILABLE);
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            logs.seedTracked(PLAYER, OTHER_CAMPAIGN);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.statusOf(PLAYER, OTHER_CAMPAIGN)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(logs.trackedCampaignId(PLAYER)).contains(CAMPAIGN);
        }

        @Test
        void tracksAnInProgressCampaignWithoutChangingStatuses() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            logs.seedTracked(PLAYER, OTHER_CAMPAIGN);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.trackedCampaignId(PLAYER)).contains(CAMPAIGN);
            assertThat(logs.statusOf(PLAYER, OTHER_CAMPAIGN)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(timeline).singleElement().isInstanceOfSatisfying(CampaignTrackingChangedEvent.class,
                    event -> {
                        assertThat(event.getPreviousCampaignId()).contains(OTHER_CAMPAIGN);
                        assertThat(event.getCampaignId()).isEqualTo(CAMPAIGN);
                    });
        }

        @Test
        void ignoresAnAlreadyTrackedCampaign() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            logs.seedTracked(PLAYER, CAMPAIGN);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(timeline).isEmpty();
        }

        @Test
        void activatesAnAvailableCampaign() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.AVAILABLE);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(CampaignStatus.IN_PROGRESS);
        }

        @Test
        void tracksAnInProgressCampaign() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.trackedCampaignId(PLAYER)).contains(CAMPAIGN);
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = {"LOCKED", "COMPLETED"})
        void ignoresNonInteractiveStatuses(CampaignStatus status) {
            // Arrange
            given(CAMPAIGN, status);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(status);
            assertThat(logs.trackedCampaignId(PLAYER)).isEmpty();
            assertThat(timeline).isEmpty();
        }

        @Test
        void ignoresAMissingStatus() {
            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(timeline).isEmpty();
        }
    }

    @Nested
    class Untrack {

        @Test
        void clearsOnlyTheSelectedCampaignAndPublishesAPlayerEvent() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            logs.seedTracked(PLAYER, CAMPAIGN);

            // Act
            lifecycle.untrack(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.trackedCampaignId(PLAYER)).isEmpty();
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(timeline).singleElement().isInstanceOfSatisfying(CampaignUntrackedEvent.class,
                    event -> {
                        assertThat(event.player()).isEqualTo(PLAYER);
                        assertThat(event.getPlayer()).isEqualTo(PLAYER);
                        assertThat(event.campaignId()).isEqualTo(CAMPAIGN);
                    });
        }

        @Test
        void ignoresUntrackWhenNothingIsTracked() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);

            // Act
            lifecycle.untrack(PLAYER, CAMPAIGN);

            // Assert
            assertThat(timeline).isEmpty();
        }

        @Test
        void doesNotClearAnotherTrackedCampaign() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            logs.seedTracked(PLAYER, OTHER_CAMPAIGN);

            // Act
            lifecycle.untrack(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.trackedCampaignId(PLAYER)).contains(OTHER_CAMPAIGN);
            assertThat(timeline).isEmpty();
        }
    }

    @Nested
    class CompleteCampaignForFinalQuest {

        @Test
        void completesClearsTrackingAndThenUnlocksDependentCampaigns() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(NEXT_CAMPAIGN, CampaignStatus.LOCKED);
            logs.seedTracked(PLAYER, CAMPAIGN);

            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, FINAL_QUEST);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(CampaignStatus.COMPLETED);
            assertThat(logs.trackedCampaignId(PLAYER)).isEmpty();
            assertThat(logs.statusOf(PLAYER, NEXT_CAMPAIGN)).contains(CampaignStatus.AVAILABLE);
            assertThat(timeline).extracting(Object::getClass)
                    .containsExactly(CampaignCompletedEvent.class, CampaignAvailableEvent.class);
        }

        @Test
        void clearsTrackingBeforePublishingCompletion() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(NEXT_CAMPAIGN, CampaignStatus.LOCKED);
            logs.seedTracked(PLAYER, CAMPAIGN);

            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, FINAL_QUEST);

            // Assert
            assertThat(trackedWhenPublished).containsExactly(Optional.empty(), Optional.empty());
        }

        @Test
        void keepsTrackingOfAnotherCampaign() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            logs.seedTracked(PLAYER, OTHER_CAMPAIGN);

            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, FINAL_QUEST);

            // Assert
            assertThat(logs.trackedCampaignId(PLAYER)).contains(OTHER_CAMPAIGN);
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
        void ignoresCampaignsThatAreNotInProgress(CampaignStatus status) {
            // Arrange
            given(CAMPAIGN, status);

            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, FINAL_QUEST);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(status);
            assertThat(timeline).isEmpty();
        }

        @Test
        void completesTheOwningCampaign() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);

            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, FINAL_QUEST);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(CampaignStatus.COMPLETED);
        }

        @Test
        void ignoresOtherCampaignQuests() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);

            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, START_QUEST);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(CampaignStatus.IN_PROGRESS);
        }

        @Test
        void ignoresStandaloneQuests() {
            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, QuestId.of("DailyChallenge"));

            // Assert
            assertThat(timeline).isEmpty();
        }

        @Test
        void ignoresAMissingDefinitionOrCompletionRule() {
            // Arrange
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            when(campaigns.findCampaignIdForQuest(QuestId.of("orphan"))).thenReturn(Optional.of(CampaignId.of("removed")));
            when(campaigns.findCampaignIdForQuest(QuestId.of("no_rule"))).thenReturn(Optional.of(OTHER_CAMPAIGN));

            // Act
            lifecycle.completeCampaignForFinalQuest(PLAYER, QuestId.of("orphan"));
            lifecycle.completeCampaignForFinalQuest(PLAYER, QuestId.of("no_rule"));

            // Assert
            assertThat(logs.statusOf(PLAYER, OTHER_CAMPAIGN)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(timeline).isEmpty();
        }
    }

    @Nested
    class UnlockEligibleCampaigns {

        @Test
        void makesACampaignWithoutRequirementsAvailable() {
            // Arrange
            given(OTHER_CAMPAIGN, CampaignStatus.LOCKED);

            // Act
            lifecycle.unlockEligibleCampaigns(PLAYER);

            // Assert
            assertThat(logs.statusOf(PLAYER, OTHER_CAMPAIGN)).contains(CampaignStatus.AVAILABLE);
            assertThat(timeline).singleElement().isInstanceOf(CampaignAvailableEvent.class);
        }

        @Test
        void keepsADependentLockedWhenItsRequirementOnlyBecameAvailableInTheSamePass() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.LOCKED);
            given(NEXT_CAMPAIGN, CampaignStatus.LOCKED);

            // Act
            lifecycle.unlockEligibleCampaigns(PLAYER);

            // Assert
            assertThat(logs.statusOf(PLAYER, CAMPAIGN)).contains(CampaignStatus.AVAILABLE);
            assertThat(logs.statusOf(PLAYER, NEXT_CAMPAIGN)).contains(CampaignStatus.LOCKED);
            assertThat(timeline).singleElement().isInstanceOfSatisfying(CampaignAvailableEvent.class,
                    event -> assertThat(event.getCampaignId()).isEqualTo(CAMPAIGN));
        }

        @Test
        void keepsACampaignLockedWhileItsRequirementIsNotMet() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(NEXT_CAMPAIGN, CampaignStatus.LOCKED);

            // Act
            lifecycle.unlockEligibleCampaigns(PLAYER);

            // Assert
            assertThat(logs.statusOf(PLAYER, NEXT_CAMPAIGN)).contains(CampaignStatus.LOCKED);
            assertThat(timeline).isEmpty();
        }

        @Test
        void publishesEachUnlockBeforeTheNextCampaignChanges() {
            // Arrange
            given(OTHER_CAMPAIGN, CampaignStatus.LOCKED);
            given(CAMPAIGN, CampaignStatus.LOCKED);
            List<Optional<CampaignStatus>> campaignStatusWhenPublished = new ArrayList<>();
            DomainEventPublisher observing = event -> {
                timeline.add(event);
                campaignStatusWhenPublished.add(logs.statusOf(PLAYER, CAMPAIGN));
            };
            CampaignLifecycleService observed =
                    new CampaignLifecycleService(logs, campaigns, questUnlocks, observing);

            // Act
            observed.unlockEligibleCampaigns(PLAYER);

            // Assert
            assertThat(timeline).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignAvailableEvent.class,
                            available -> assertThat(available.getCampaignId()).isEqualTo(OTHER_CAMPAIGN)),
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignAvailableEvent.class,
                            available -> assertThat(available.getCampaignId()).isEqualTo(CAMPAIGN)));
            assertThat(campaignStatusWhenPublished)
                    .as("the first event sees the second campaign still locked")
                    .containsExactly(Optional.of(CampaignStatus.LOCKED), Optional.of(CampaignStatus.AVAILABLE));
        }

        @Test
        void changesNothingWhenARequirementCannotBeEvaluated() {
            // Arrange
            given(OTHER_CAMPAIGN, CampaignStatus.LOCKED);
            given(UNTYPED_CAMPAIGN, CampaignStatus.LOCKED);
            Campaign untyped = campaign(UNTYPED_CAMPAIGN);
            untyped.setRequirements(List.of(requirementWithoutType(CAMPAIGN)));
            when(campaigns.findById(UNTYPED_CAMPAIGN)).thenReturn(Optional.of(untyped));

            // Act & Assert
            assertThatThrownBy(() -> lifecycle.unlockEligibleCampaigns(PLAYER))
                    .as("the evaluator fails on the requirement without a type")
                    .isInstanceOf(NullPointerException.class);
            assertThat(logs.statusOf(PLAYER, OTHER_CAMPAIGN))
                    .as("the campaign before the failing one stays locked")
                    .contains(CampaignStatus.LOCKED);
            assertThat(logs.isDirty(PLAYER)).isFalse();
            assertThat(timeline).isEmpty();

            // Arrange & Act: a later successful transition publishes only its own event
            given(CAMPAIGN, CampaignStatus.AVAILABLE);
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.isDirty(PLAYER)).isTrue();
            assertThat(timeline).noneMatch(CampaignAvailableEvent.class::isInstance);
            assertThat(timeline.get(0)).isInstanceOf(CampaignActivatedEvent.class);
        }
    }

    @Nested
    class DirtyTracking {

        @Test
        void marksThePlayerDirtyWhenAnAvailableCampaignIsActivated() {
            // Arrange
            given(CAMPAIGN, CampaignStatus.AVAILABLE);

            // Act
            lifecycle.interact(PLAYER, CAMPAIGN);

            // Assert
            assertThat(logs.isDirty(PLAYER)).isTrue();
        }

        @Test
        void leavesThePlayerCleanWhenAnInteractionChangesNothing() {
            // Arrange: NEXT_CAMPAIGN stays locked because CAMPAIGN is not completed
            given(CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(OTHER_CAMPAIGN, CampaignStatus.IN_PROGRESS);
            given(NEXT_CAMPAIGN, CampaignStatus.LOCKED);
            logs.seedTracked(PLAYER, OTHER_CAMPAIGN);

            // Act
            lifecycle.interact(PLAYER, NEXT_CAMPAIGN);
            lifecycle.untrack(PLAYER, CAMPAIGN);
            lifecycle.unlockEligibleCampaigns(PLAYER);

            // Assert
            assertThat(logs.isDirty(PLAYER)).isFalse();
            assertThat(timeline).isEmpty();
        }
    }

    private void given(CampaignId campaignId, CampaignStatus status) {
        logs.seed(PLAYER, campaignId, status);
    }

    private static Campaign campaign(CampaignId id) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setQuests(List.of());
        return campaign;
    }

    private static CampaignRequirement requirementWithoutType(CampaignId campaignId) {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setCampaign(campaignId);
        return requirement;
    }

    private static CampaignRequirement completed(CampaignId campaignId) {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(campaignId);
        return requirement;
    }

}
