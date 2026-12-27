package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterQuestProgressListenerTest {

    private static final UUID PLAYER_ID = UUID.fromString("a3e0d3f7-f0b6-4fb1-a11d-92be6253c7b4");
    private static final EncounterId ENCOUNTER_ID = EncounterId.of("morwens_end");

    private EventBus eventBus;
    private QuestProgressRecorder progressRecorder;
    private PlayerLoadCoordinator playerLoads;
    private EncounterQuestProgressListener listener;
    private PlayerLoadCoordinator.Session login;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        progressRecorder = mock(QuestProgressRecorder.class);
        playerLoads = new PlayerLoadCoordinator();
        listener = new EncounterQuestProgressListener(
                mock(DomainEventSubscriptions.class), progressRecorder, playerLoads);
        eventBus.register(listener);
        login = PlayerLogins.join(playerLoads, PLAYER_ID);
        playerLoads.applyLoadedData(login, () -> { });
    }

    @Nested
    class Registration {

        @Test
        void registersAndUnregistersThroughDomainEventSubscriptions() {
            // Arrange
            EventBus bus = new EventBus();
            var subscriptions = new GreenrobotDomainEventSubscriptions(bus);
            var registered = new EncounterQuestProgressListener(
                    subscriptions, progressRecorder, playerLoads);

            // Act
            registered.registerEventHandlers();
            boolean isRegistered = bus.isRegistered(registered);
            registered.unregisterEventHandlers();

            // Assert
            assertThat(isRegistered).isTrue();
            assertThat(bus.isRegistered(registered)).isFalse();
        }
    }

    @Nested
    class OnEncounterFinished {

        @Test
        void forwardsCompletedEncounterForCurrentSession() {
            // Act
            eventBus.post(event(login.generation(), EncounterOutcome.COMPLETED));

            // Assert
            verify(progressRecorder).onEncounterCompleted(PLAYER_ID, ENCOUNTER_ID);
        }

        @Test
        void ignoresFailedEncounter() {
            // Act
            eventBus.post(event(login.generation(), EncounterOutcome.FAILED));

            // Assert
            verifyNoInteractions(progressRecorder);
        }

        @Test
        void ignoresCompletedEncounterFromStaleLoginGeneration() {
            // Arrange
            var newer = PlayerLogins.join(playerLoads, PLAYER_ID);
            playerLoads.applyLoadedData(newer, () -> { });

            // Act
            eventBus.post(event(login.generation(), EncounterOutcome.COMPLETED));

            // Assert
            verifyNoInteractions(progressRecorder);
        }

        @Test
        void appliesCompletedEncounterBeforeCacheHandoverOnRejoin() {
            // Arrange
            PlayerLogins.leave(playerLoads, PLAYER_ID);
            PlayerLogins.join(playerLoads, PLAYER_ID);

            // Act
            eventBus.post(event(login.generation(), EncounterOutcome.COMPLETED));

            // Assert
            verify(progressRecorder).onEncounterCompleted(PLAYER_ID, ENCOUNTER_ID);
        }

        @Test
        void ignoresCompletedEncounterForUnloadedPlayer() {
            // Arrange
            PlayerLogins.leave(playerLoads, PLAYER_ID);
            playerLoads.applyIfInactive(login, () -> true, () -> { });

            // Act
            eventBus.post(event(login.generation(), EncounterOutcome.COMPLETED));

            // Assert
            verifyNoInteractions(progressRecorder);
        }

        @Test
        void stopsReceivingEventsAfterUnregister() {
            // Arrange
            eventBus.unregister(listener);

            // Act
            eventBus.post(event(login.generation(), EncounterOutcome.COMPLETED));

            // Assert
            verifyNoMoreInteractions(progressRecorder);
        }
    }

    private static EncounterFinishedEvent event(long generation, EncounterOutcome outcome) {
        return new EncounterFinishedEvent(UUID.randomUUID(), PLAYER_ID, ENCOUNTER_ID, generation, outcome);
    }
}
