package io.github.kevinkowalczyk.adventara.encounters.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartAnsweredEvent;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventEncounterStartFeedbackTest {
    @Test
    void sendPublishesExactlyOneAnswerEvent() {
        // Arrange
        var events = new RecordingDomainEventPublisher();
        UUID player = UUID.randomUUID();

        // Act
        new EventEncounterStartFeedback(events).send(player, EncounterStartResult.ALREADY_RUNNING);

        // Assert
        assertThat(events.events()).containsExactly(
                new EncounterStartAnsweredEvent(player, EncounterStartResult.ALREADY_RUNNING));
    }
}
