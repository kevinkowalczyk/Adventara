package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestReadinessUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QuestLifecycleEventListenerTest {

    private static final UUID PLAYER = UUID.randomUUID();
    private static final QuestId QUEST = QuestId.of("gather_timber");

    private final DomainEventSubscriptions subscriptions = mock(DomainEventSubscriptions.class);
    private final QuestInteractionUseCase interactions = mock(QuestInteractionUseCase.class);
    private final QuestReadinessUseCase readiness = mock(QuestReadinessUseCase.class);
    private final QuestLifecycleEventListener listener =
            new QuestLifecycleEventListener(subscriptions, interactions, readiness);

    @Test
    void onQuestReady_ShouldMarkTheQuestReady() {
        listener.onQuestReady(new QuestReadyEvent(PLAYER, QUEST));

        verify(readiness).markReady(PLAYER, QUEST);
        verifyNoInteractions(interactions);
    }

    @Test
    void onQuestInteraction_ShouldDelegateTheJournalInteraction() {
        listener.onQuestInteraction(new QuestInteractionEvent(PLAYER, QUEST));

        verify(interactions).interact(PLAYER, QUEST);
        verifyNoInteractions(readiness);
    }

    @Test
    void onNpcInteraction_ShouldDelegateWithTheNpcIdentity() {
        listener.onNpcInteraction(new NpcInteractionEvent(PLAYER, QUEST, NpcId.of("miner")));

        verify(interactions).interactAtNpc(PLAYER, QUEST, NpcId.of("miner"));
    }

    @Test
    void lifecycleHooks_ShouldRegisterAndUnregisterThemselves() {
        listener.registerEventHandlers();
        listener.unregisterEventHandlers();

        verify(subscriptions).register(listener);
        verify(subscriptions).unregister(listener);
    }
}
