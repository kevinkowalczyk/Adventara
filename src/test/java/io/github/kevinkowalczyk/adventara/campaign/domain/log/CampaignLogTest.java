package io.github.kevinkowalczyk.adventara.campaign.domain.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CampaignLogTest {

    private static final CampaignId STORY = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST = CampaignId.of("school_playtest");
    private static final CampaignId FOLLOW_UP = CampaignId.of("follow_up");
    private static final CampaignId UNKNOWN = CampaignId.of("unknown");

    private final UUID player = UUID.randomUUID();

    @Nested
    class Empty {

        @Test
        void hasNoStatusesNoTrackingAndNoEvents() {
            // Arrange
            CampaignLog log = CampaignLog.empty(player);

            // Act & Assert
            assertThat(log.player()).isEqualTo(player);
            assertThat(log.statuses().statuses()).isEmpty();
            assertThat(log.trackedCampaign()).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Activate {

        @Test
        void movesAvailableCampaignToInProgressAndTracksItBeforeRecordingActivation() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.AVAILABLE), Optional.empty());

            // Act
            boolean changed = log.activate(STORY);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(log.trackedCampaign()).contains(STORY);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignActivatedEvent.class,
                            activated -> assertThat(activated.getCampaignId()).isEqualTo(STORY)));
        }

        @Test
        void replacesThePreviouslyTrackedCampaignWithoutRecordingTrackingChanged() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.AVAILABLE,
                    PLAYTEST, CampaignStatus.IN_PROGRESS), Optional.of(PLAYTEST));

            // Act
            log.activate(STORY);

            // Assert
            assertThat(log.trackedCampaign()).contains(STORY);
            assertThat(log.pullEvents()).hasExactlyElementsOfTypes(CampaignActivatedEvent.class);
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
        void ignoresCampaignsThatAreNotAvailable(CampaignStatus status) {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, status), Optional.empty());

            // Act
            boolean changed = log.activate(STORY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(STORY)).contains(status);
            assertThat(log.trackedCampaign()).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void ignoresUnknownCampaigns() {
            // Arrange
            CampaignLog log = CampaignLog.empty(player);

            // Act
            boolean changed = log.activate(UNKNOWN);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(UNKNOWN)).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Complete {

        @Test
        void movesInProgressCampaignToCompletedAndRecordsCompletion() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.IN_PROGRESS), Optional.empty());

            // Act
            boolean changed = log.complete(STORY);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.COMPLETED);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignCompletedEvent.class,
                            completed -> assertThat(completed.getCampaignId()).isEqualTo(STORY)));
        }

        @Test
        void clearsTrackingWithoutRecordingUntracked() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.IN_PROGRESS), Optional.of(STORY));

            // Act
            log.complete(STORY);

            // Assert
            assertThat(log.trackedCampaign()).isEmpty();
            assertThat(log.pullEvents()).hasExactlyElementsOfTypes(CampaignCompletedEvent.class);
        }

        @Test
        void keepsTrackingOfAnotherCampaign() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.IN_PROGRESS,
                    PLAYTEST, CampaignStatus.IN_PROGRESS), Optional.of(PLAYTEST));

            // Act
            log.complete(STORY);

            // Assert
            assertThat(log.trackedCampaign()).contains(PLAYTEST);
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
        void ignoresCampaignsThatAreNotInProgress(CampaignStatus status) {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, status), Optional.empty());

            // Act
            boolean changed = log.complete(STORY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(STORY)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class EligibleForUnlock {

        @Test
        void returnsACampaignWithoutRequirementsWithoutChangingIt() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.LOCKED), Optional.empty());

            // Act
            List<CampaignId> eligible = log.eligibleForUnlock(List.of(campaign(STORY)));

            // Assert
            assertThat(eligible).containsExactly(STORY);
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.LOCKED);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void returnsEligibleCampaignsInTheGivenOrder() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.LOCKED,
                    PLAYTEST, CampaignStatus.LOCKED), Optional.empty());

            // Act
            List<CampaignId> eligible = log.eligibleForUnlock(List.of(campaign(PLAYTEST), campaign(STORY)));

            // Assert
            assertThat(eligible).containsExactly(PLAYTEST, STORY);
        }

        @Test
        void returnsACampaignWhoseRequirementIsCompleted() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.COMPLETED,
                    FOLLOW_UP, CampaignStatus.LOCKED), Optional.empty());

            // Act
            List<CampaignId> eligible = log.eligibleForUnlock(List.of(campaignRequiring(FOLLOW_UP, STORY)));

            // Assert
            assertThat(eligible).containsExactly(FOLLOW_UP);
            assertThat(log.statusOf(FOLLOW_UP)).contains(CampaignStatus.LOCKED);
        }

        @Test
        void omitsACampaignWhileItsRequirementIsNotMet() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.IN_PROGRESS,
                    FOLLOW_UP, CampaignStatus.LOCKED), Optional.empty());

            // Act
            List<CampaignId> eligible = log.eligibleForUnlock(List.of(campaignRequiring(FOLLOW_UP, STORY)));

            // Assert
            assertThat(eligible).isEmpty();
            assertThat(log.statusOf(FOLLOW_UP)).contains(CampaignStatus.LOCKED);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void reevaluatesRequirementsAgainstTheStatusesAfterAnUnlock() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.LOCKED,
                    FOLLOW_UP, CampaignStatus.LOCKED), Optional.empty());
            List<Campaign> definitions = List.of(campaign(STORY), campaignRequiring(FOLLOW_UP, STORY));
            List<CampaignId> eligibleBefore = log.eligibleForUnlock(definitions);

            // Act
            log.unlock(STORY);

            // Assert
            assertThat(eligibleBefore).containsExactly(STORY);
            assertThat(log.eligibleForUnlock(definitions)).isEmpty();
            assertThat(log.statusOf(FOLLOW_UP)).contains(CampaignStatus.LOCKED);
        }

        @Test
        void leavesTheLogUntouchedWhenARequirementCannotBeEvaluated() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.LOCKED,
                    FOLLOW_UP, CampaignStatus.LOCKED), Optional.empty());
            List<Campaign> definitions = List.of(campaign(STORY), campaignRequirementWithoutType(FOLLOW_UP, STORY));

            // Act & Assert
            assertThatThrownBy(() -> log.eligibleForUnlock(definitions))
                    .isInstanceOf(NullPointerException.class);
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.LOCKED);
            assertThat(log.pullEvents()).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "LOCKED", mode = EnumSource.Mode.EXCLUDE)
        void ignoresCampaignsThatAreNotLocked(CampaignStatus status) {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, status), Optional.empty());

            // Act
            List<CampaignId> eligible = log.eligibleForUnlock(List.of(campaign(STORY)));

            // Assert
            assertThat(eligible).isEmpty();
            assertThat(log.statusOf(STORY)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void ignoresDefinitionsWithoutAStatus() {
            // Arrange
            CampaignLog log = CampaignLog.empty(player);

            // Act
            List<CampaignId> eligible = log.eligibleForUnlock(List.of(campaign(UNKNOWN)));

            // Assert
            assertThat(eligible).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Unlock {

        @Test
        void movesALockedCampaignToAvailableAndRecordsAvailable() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.LOCKED), Optional.empty());

            // Act
            boolean changed = log.unlock(STORY);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.AVAILABLE);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignAvailableEvent.class,
                            available -> assertThat(available.getCampaignId()).isEqualTo(STORY)));
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "LOCKED", mode = EnumSource.Mode.EXCLUDE)
        void ignoresCampaignsThatAreNotLocked(CampaignStatus status) {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, status), Optional.empty());

            // Act
            boolean changed = log.unlock(STORY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(STORY)).contains(status);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void ignoresUnknownCampaigns() {
            // Arrange
            CampaignLog log = CampaignLog.empty(player);

            // Act
            boolean changed = log.unlock(UNKNOWN);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.statusOf(UNKNOWN)).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Track {

        @Test
        void tracksAnInProgressCampaignAndRecordsThePreviouslyTrackedOne() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.IN_PROGRESS,
                    PLAYTEST, CampaignStatus.IN_PROGRESS), Optional.of(PLAYTEST));

            // Act
            boolean changed = log.track(STORY);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.trackedCampaign()).contains(STORY);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignTrackingChangedEvent.class,
                            changedEvent -> {
                                assertThat(changedEvent.getPreviousCampaignId()).contains(PLAYTEST);
                                assertThat(changedEvent.getCampaignId()).isEqualTo(STORY);
                            }));
        }

        @Test
        void recordsAnEmptyPreviousCampaignWhenNothingWasTracked() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.IN_PROGRESS), Optional.empty());

            // Act
            log.track(STORY);

            // Assert
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignTrackingChangedEvent.class,
                            changedEvent -> assertThat(changedEvent.getPreviousCampaignId()).isEmpty()));
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
        void ignoresCampaignsThatAreNotInProgress(CampaignStatus status) {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, status), Optional.empty());

            // Act
            boolean changed = log.track(STORY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.trackedCampaign()).isEmpty();
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void ignoresACampaignThatIsAlreadyTracked() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.IN_PROGRESS), Optional.of(STORY));

            // Act
            boolean changed = log.track(STORY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class Untrack {

        @Test
        void clearsTheTrackedCampaignAndRecordsUntracked() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.IN_PROGRESS), Optional.of(STORY));

            // Act
            boolean changed = log.untrack(STORY);

            // Assert
            assertThat(changed).isTrue();
            assertThat(log.trackedCampaign()).isEmpty();
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(log.pullEvents()).satisfiesExactly(
                    event -> assertThat(event).isInstanceOfSatisfying(CampaignUntrackedEvent.class,
                            untracked -> assertThat(untracked.campaignId()).isEqualTo(STORY)));
        }

        @Test
        void leavesAnotherTrackedCampaignAlone() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.IN_PROGRESS,
                    PLAYTEST, CampaignStatus.IN_PROGRESS), Optional.of(PLAYTEST));

            // Act
            boolean changed = log.untrack(STORY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.trackedCampaign()).contains(PLAYTEST);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void ignoresWhenNothingIsTracked() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.IN_PROGRESS), Optional.empty());

            // Act
            boolean changed = log.untrack(STORY);

            // Assert
            assertThat(changed).isFalse();
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    @Nested
    class AddMissing {

        @Test
        void addsUnknownCampaignsAsLockedWithoutEvents() {
            // Arrange
            CampaignLog log = CampaignLog.empty(player);

            // Act
            List<CampaignId> added = log.addMissing(List.of(STORY, PLAYTEST));

            // Assert
            assertThat(added).containsExactly(STORY, PLAYTEST);
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.LOCKED);
            assertThat(log.statusOf(PLAYTEST)).contains(CampaignStatus.LOCKED);
            assertThat(log.pullEvents()).isEmpty();
        }

        @Test
        void keepsExistingStatusesAndAddsOnlyTheMissingOnes() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.COMPLETED), Optional.empty());

            // Act
            List<CampaignId> added = log.addMissing(List.of(STORY, PLAYTEST));

            // Assert
            assertThat(added).containsExactly(PLAYTEST);
            assertThat(log.statusOf(STORY)).contains(CampaignStatus.COMPLETED);
        }
    }

    @Nested
    class Restore {

        @Test
        void keepsStatusesAndAnInProgressTrackedCampaign() {
            // Arrange
            PlayerCampaignStatuses statuses = new PlayerCampaignStatuses(player, Map.of(
                    STORY, CampaignStatus.IN_PROGRESS,
                    PLAYTEST, CampaignStatus.COMPLETED));

            // Act
            CampaignLog log = CampaignLog.restore(statuses, Optional.of(STORY));

            // Assert
            assertThat(log.statuses()).isEqualTo(statuses);
            assertThat(log.trackedCampaign()).contains(STORY);
            assertThat(log.pullEvents()).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
        void dropsATrackedCampaignThatIsNotInProgress(CampaignStatus status) {
            // Arrange
            PlayerCampaignStatuses statuses = new PlayerCampaignStatuses(player, Map.of(STORY, status));

            // Act
            CampaignLog log = CampaignLog.restore(statuses, Optional.of(STORY));

            // Assert
            assertThat(log.trackedCampaign()).isEmpty();
            assertThat(log.statusOf(STORY)).contains(status);
        }

        @Test
        void dropsATrackedCampaignWithoutAStatus() {
            // Arrange
            PlayerCampaignStatuses statuses = PlayerCampaignStatuses.empty(player);

            // Act
            CampaignLog log = CampaignLog.restore(statuses, Optional.of(STORY));

            // Assert
            assertThat(log.trackedCampaign()).isEmpty();
        }
    }

    @Nested
    class Snapshot {

        @Test
        void containsTheStatusesAndTheTrackedCampaign() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.IN_PROGRESS), Optional.of(STORY));

            // Act
            CampaignLogSnapshot snapshot = log.snapshot();

            // Assert
            assertThat(snapshot.statuses().statuses()).containsExactlyEntriesOf(Map.of(STORY, CampaignStatus.IN_PROGRESS));
            assertThat(snapshot.trackedCampaign()).contains(STORY);
        }

        @Test
        void isNotAffectedByLaterChanges() {
            // Arrange
            CampaignLog log = logWith(Map.of(STORY, CampaignStatus.AVAILABLE), Optional.empty());
            CampaignLogSnapshot before = log.snapshot();

            // Act
            log.activate(STORY);

            // Assert
            assertThat(before.statuses().statuses()).containsExactlyEntriesOf(Map.of(STORY, CampaignStatus.AVAILABLE));
            assertThat(before.trackedCampaign()).isEmpty();
        }
    }

    @Nested
    class PullEvents {

        @Test
        void returnsTheRecordedEventsInOrderAndClearsThem() {
            // Arrange
            CampaignLog log = logWith(Map.of(
                    STORY, CampaignStatus.AVAILABLE,
                    PLAYTEST, CampaignStatus.IN_PROGRESS), Optional.of(PLAYTEST));
            log.activate(STORY);
            log.untrack(STORY);

            // Act
            List<DomainEvent> events = log.pullEvents();

            // Assert
            assertThat(events).hasExactlyElementsOfTypes(CampaignActivatedEvent.class, CampaignUntrackedEvent.class);
            assertThat(log.pullEvents()).isEmpty();
        }
    }

    private CampaignLog logWith(Map<CampaignId, CampaignStatus> statuses, Optional<CampaignId> tracked) {
        return CampaignLog.restore(new PlayerCampaignStatuses(player, statuses), tracked);
    }

    private static Campaign campaign(CampaignId id) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        return campaign;
    }

    private static Campaign campaignRequirementWithoutType(CampaignId id, CampaignId required) {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setCampaign(required);
        Campaign campaign = campaign(id);
        campaign.setRequirements(List.of(requirement));
        return campaign;
    }

    private static Campaign campaignRequiring(CampaignId id, CampaignId required) {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(required);
        Campaign campaign = campaign(id);
        campaign.setRequirements(List.of(requirement));
        return campaign;
    }
}
