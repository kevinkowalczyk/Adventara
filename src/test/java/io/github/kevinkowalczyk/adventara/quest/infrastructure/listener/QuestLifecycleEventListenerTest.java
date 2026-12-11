package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestReadinessUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestLifecycleEventListenerTest {

    private static final UUID PLAYER = UUID.randomUUID();
    private static final QuestId QUEST = QuestId.of("gather_timber");

    private final DomainEventSubscriptions subscriptions = mock(DomainEventSubscriptions.class);
    private final QuestInteractionUseCase interactions = mock(QuestInteractionUseCase.class);
    private final QuestReadinessUseCase readiness = mock(QuestReadinessUseCase.class);
    private final QuestLifecycleEventListener listener =
            new QuestLifecycleEventListener(subscriptions, interactions, readiness);

    @Nested
    class OnQuestReady {

        @Test
        void marksTheQuestReady() {
            // Act
            listener.onQuestReady(new QuestReadyEvent(PLAYER, QUEST));

            // Assert
            verify(readiness).markReady(PLAYER, QUEST);
            verifyNoInteractions(interactions);
        }
    }

    @Nested
    class OnQuestInteraction {

        @Test
        void delegatesTheJournalInteraction() {
            // Act
            listener.onQuestInteraction(new QuestInteractionEvent(PLAYER, QUEST));

            // Assert
            verify(interactions).interact(PLAYER, QUEST);
            verifyNoInteractions(readiness);
        }
    }

    @Nested
    class OnNpcInteraction {

        @Test
        void delegatesWithTheNpcIdentity() {
            // Act
            listener.onNpcInteraction(new NpcInteractionEvent(PLAYER, QUEST, NpcId.of("miner")));

            // Assert
            verify(interactions).interactAtNpc(PLAYER, QUEST, NpcId.of("miner"));
        }
    }

    @Nested
    class LifecycleHooks {

        @Test
        void registerAndUnregisterThemselves() {
            // Act
            listener.registerEventHandlers();
            listener.unregisterEventHandlers();

            // Assert
            verify(subscriptions).register(listener);
            verify(subscriptions).unregister(listener);
        }
    }
}
