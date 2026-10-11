package de.htwsaar.stl.adventara.encounters.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartAnsweredEvent;
import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartResult;
import de.htwsaar.stl.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventEncounterStartFeedbackTest {
    @Test
    void send_ShouldPublishExactlyOneAnswerEvent() {
        var events = new RecordingDomainEventPublisher();
        UUID player = UUID.randomUUID();

        new EventEncounterStartFeedback(events).send(player, EncounterStartResult.ALREADY_RUNNING);

        assertThat(events.events()).containsExactly(
                new EncounterStartAnsweredEvent(player, EncounterStartResult.ALREADY_RUNNING));
    }
}
