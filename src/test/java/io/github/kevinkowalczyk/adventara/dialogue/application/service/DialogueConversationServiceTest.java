package io.github.kevinkowalczyk.adventara.dialogue.application.service;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.FakeDialogueMovementLock;
import io.github.kevinkowalczyk.adventara.testsupport.FixedDialogueConditionSource;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryDialogueDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDialoguePresenter;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.LockResult;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DialogueConversationServiceTest {
    private static final NpcId NPC = NpcId.of("miner");
    private static final UUID PLAYER = UUID.randomUUID();
    private static final DialogueInput NONE = DialogueInput.NONE;
    private static final DialogueInput UP = new DialogueInput(true, false, false, false);
    private static final DialogueInput DOWN = new DialogueInput(false, true, false, false);
    private static final DialogueInput JUMP = new DialogueInput(false, false, true, false);
    private static final DialogueInput SNEAK = new DialogueInput(false, false, false, true);

    private final InMemoryDialogueDefinitions definitions = new InMemoryDialogueDefinitions();
    private final FixedDialogueConditionSource conditions = new FixedDialogueConditionSource();
    private final RecordingDialoguePresenter presenter = new RecordingDialoguePresenter();
    private final FakeDialogueMovementLock lock = new FakeDialogueMovementLock();
    private final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();
    private final QuestInteractionUseCase quests = mock(QuestInteractionUseCase.class);
    private final NpcCatalogQuery npcs = mock(NpcCatalogQuery.class);
    private final NpcQuestMenuPort questMenu = mock(NpcQuestMenuPort.class);

    private DialogueConversationService service;

    @BeforeEach
    void setUp() {
        service = new DialogueConversationService(quests, definitions, npcs, conditions,
                presenter, lock, questMenu, events);
        when(npcs.displayNameOf(NPC)).thenReturn("Miner Bob");
    }

    private static DialogueChoice close(String text) {
        return new DialogueChoice(text, null, null, DialogueAction.CLOSE);
    }

    private static ConditionContext context(Map<QuestId, QuestStatus> quests) {
        return new ConditionContext(quests, List.of(), Map.of());
    }

    private Dialogue givenDialogue(DialogueChoice... choices) {
        Dialogue dialogue = new Dialogue(DialogueId.of("intro"), "start",
                Map.of("start", new DialogueNode("Hello", List.of(choices))));
        definitions.put(NPC, dialogue);
        return dialogue;
    }

    @Test
    void start_ShouldReturnFalseWithoutDialoguesOrAvailableDialogue() {
        assertThat(service.start(PLAYER, NPC, NONE)).isFalse();

        definitions.put(NPC, new Dialogue(DialogueId.of("locked"), "start",
                Map.of("start", new DialogueNode("Hi", List.of())),
                List.of(new QuestCondition(QuestId.of("q"), QuestStatus.COMPLETED)), 0));
        assertThat(service.start(PLAYER, NPC, NONE)).isFalse();
        assertThat(service.isActive(PLAYER)).isFalse();
        assertThat(presenter.views()).isEmpty();
    }

    @Test
    void start_ShouldShowTheFirstNodeUnderTheSpeakerName() {
        givenDialogue(close("Ask"), close("Leave"));

        assertThat(service.start(PLAYER, NPC, NONE)).isTrue();

        assertThat(service.isActive(PLAYER)).isTrue();
        assertThat(presenter.lastView().speakerName()).isEqualTo("Miner Bob");
        assertThat(presenter.lastView().text()).isEqualTo("Hello");
        assertThat(presenter.lastView().choiceTexts()).containsExactly("Ask", "Leave");
        assertThat(presenter.lastView().selectedIndex()).isZero();
    }

    @Test
    void start_ShouldFallBackToTheNpcIdWithoutDisplayName() {
        when(npcs.displayNameOf(NPC)).thenReturn(NPC.value());
        givenDialogue(close("Leave"));

        service.start(PLAYER, NPC, NONE);
        assertThat(presenter.lastView().speakerName()).isEqualTo(NPC.value());

        when(npcs.displayNameOf(NPC)).thenReturn(NPC.value());
        service.start(PLAYER, NPC, NONE);
        assertThat(presenter.lastView().speakerName()).isEqualTo(NPC.value());
    }

    @Test
    void start_ShouldEndTheRunningConversationFirst() {
        givenDialogue(close("Leave"));
        service.start(PLAYER, NPC, NONE);
        int unlocksBefore = lock.unlocks();

        service.start(PLAYER, NPC, NONE);

        assertThat(presenter.closedSessions()).hasSize(1);
        assertThat(lock.unlocks()).isEqualTo(unlocksBefore + 1);
        assertThat(service.isActive(PLAYER)).isTrue();
    }

    @Test
    void start_ShouldReportHandledWithoutSessionWhenThePlayerIsUnavailable() {
        givenDialogue(close("Leave"));
        lock.nextResult(LockResult.PLAYER_UNAVAILABLE);

        assertThat(service.start(PLAYER, NPC, NONE)).isTrue();

        assertThat(service.isActive(PLAYER)).isFalse();
        assertThat(presenter.cannotStartCount()).isZero();
        assertThat(presenter.views()).isEmpty();
    }

    @Test
    void start_ShouldTellThePlayerWhenTheLockIsRefused() {
        givenDialogue(close("Leave"));
        lock.nextResult(LockResult.REFUSED);

        assertThat(service.start(PLAYER, NPC, NONE)).isTrue();

        assertThat(service.isActive(PLAYER)).isFalse();
        assertThat(presenter.cannotStartCount()).isEqualTo(1);
        assertThat(presenter.views()).isEmpty();
    }

    @Test
    void handleInput_ShouldIgnoreKeysHeldWhenTheConversationStarted() {
        givenDialogue(close("Ask"), close("Leave"));
        service.start(PLAYER, NPC, UP);

        service.handleInput(PLAYER, UP);
        assertThat(presenter.views()).hasSize(1);

        service.handleInput(PLAYER, NONE);
        service.handleInput(PLAYER, UP);

        assertThat(presenter.lastView().selectedIndex())
                .as("moving up from the first choice wraps to the last")
                .isEqualTo(1);
    }

    @Test
    void handleInput_ShouldNavigateCyclicallyAndIgnoreSimultaneousMovement() {
        givenDialogue(close("A"), close("B"), close("C"));
        service.start(PLAYER, NPC, NONE);

        service.handleInput(PLAYER, DOWN);
        assertThat(presenter.lastView().selectedIndex()).isEqualTo(1);
        service.handleInput(PLAYER, NONE);
        service.handleInput(PLAYER, new DialogueInput(true, true, false, false));
        assertThat(presenter.views()).hasSize(2);
        service.handleInput(PLAYER, NONE);
        service.handleInput(PLAYER, DOWN);
        service.handleInput(PLAYER, NONE);
        service.handleInput(PLAYER, DOWN);
        assertThat(presenter.lastView().selectedIndex()).isZero();
    }

    @Test
    void handleInput_ShouldLeaveBeforeConfirmingAndEndTheSession() {
        givenDialogue(new DialogueChoice("Help", null, QuestId.of("q"), null, DialogueAction.ACCEPT_QUEST, List.of()));
        service.start(PLAYER, NPC, NONE);

        service.handleInput(PLAYER, new DialogueInput(false, false, true, true));

        assertThat(service.isActive(PLAYER)).isFalse();
        assertThat(lock.isLocked(PLAYER)).isFalse();
        verify(quests, never()).acceptFromDialogue(PLAYER, QuestId.of("q"));
    }

    @Test
    void handleInput_ShouldDoNothingWithoutTheMovementLock() {
        givenDialogue(close("A"), close("B"));
        service.start(PLAYER, NPC, NONE);
        lock.unlock(PLAYER);

        service.handleInput(PLAYER, DOWN);

        assertThat(presenter.views()).hasSize(1);
    }

    @Test
    void confirm_ShouldEndAConversationWithoutChoices() {
        givenDialogue();
        service.start(PLAYER, NPC, NONE);

        service.handleInput(PLAYER, JUMP);

        assertThat(service.isActive(PLAYER)).isFalse();
    }

    @Test
    void confirm_ShouldOpenTheQuestMenuAfterReleasingThePlayer() {
        givenDialogue(new DialogueChoice("Quests", null, null, null, DialogueAction.OPEN_QUESTS, List.of()));
        service.start(PLAYER, NPC, NONE);

        service.handleInput(PLAYER, JUMP);

        assertThat(service.isActive(PLAYER)).isFalse();
        assertThat(lock.isLocked(PLAYER)).isFalse();
        verify(questMenu).open(PLAYER, NPC, "Miner Bob");
    }

    @Test
    void confirm_ShouldAcceptTheQuestOnlyAfterTheSessionEnded() {
        givenDialogue(new DialogueChoice("Accept", null, QuestId.of("visible"), null, DialogueAction.ACCEPT_QUEST, List.of()));
        service.start(PLAYER, NPC, NONE);

        service.handleInput(PLAYER, JUMP);

        verify(quests).acceptFromDialogue(PLAYER, QuestId.of("visible"));
        assertThat(service.isActive(PLAYER)).isFalse();
        assertThat(presenter.closedSessions()).hasSize(1);
    }

    @Test
    void confirm_ShouldPublishExactlyOneEncounterRequest() {
        givenDialogue(new DialogueChoice("Fight", null, null, EncounterId.of("farmer_rescue"),
                DialogueAction.START_ENCOUNTER, List.of()));
        service.start(PLAYER, NPC, NONE);

        service.handleInput(PLAYER, JUMP);

        assertThat(events.eventsOf(EncounterStartRequestedEvent.class)).singleElement()
                .satisfies(event -> {
                    assertThat(event.getPlayer()).isEqualTo(PLAYER);
                    assertThat(event.npcId()).isEqualTo(NPC);
                    assertThat(event.encounterId()).isEqualTo(EncounterId.of("farmer_rescue"));
                });
    }

    @Test
    void confirm_ShouldAdvanceToTheNextNodeWithItsAvailableChoices() {
        DialogueChoice hidden = new DialogueChoice("Hidden", null, null, null, DialogueAction.CLOSE,
                List.of(new QuestCondition(QuestId.of("q"), QuestStatus.COMPLETED)));
        DialogueChoice visible = close("Visible");
        Dialogue dialogue = new Dialogue(DialogueId.of("intro"), "start", Map.of(
                "start", new DialogueNode("Hello", List.of(new DialogueChoice("Next", "follow", null, null))),
                "follow", new DialogueNode("Next", List.of(hidden, visible))));
        definitions.put(NPC, dialogue);
        service.start(PLAYER, NPC, NONE);

        service.handleInput(PLAYER, JUMP);

        assertThat(service.isActive(PLAYER)).isTrue();
        assertThat(presenter.lastView().text()).isEqualTo("Next");
        assertThat(presenter.lastView().choiceTexts()).containsExactly("Visible");
        assertThat(presenter.lastView().selectedIndex()).isZero();
    }

    @Test
    void confirm_ShouldRefreshWithoutActingWhenTheChoiceBecameUnavailable() {
        DialogueChoice offer = new DialogueChoice("Accept", null, QuestId.of("quest"), null,
                DialogueAction.ACCEPT_QUEST, List.of(new QuestCondition(QuestId.of("gate"), QuestStatus.COMPLETED)));
        givenDialogue(offer);
        conditions.set(context(Map.of(QuestId.of("gate"), QuestStatus.COMPLETED)));
        service.start(PLAYER, NPC, NONE);
        conditions.set(context(Map.of(QuestId.of("gate"), QuestStatus.ACTIVE)));

        service.handleInput(PLAYER, JUMP);

        assertThat(service.isActive(PLAYER)).isTrue();
        verify(quests, never()).acceptFromDialogue(PLAYER, QuestId.of("quest"));
        assertThat(presenter.lastView().choiceTexts()).isEmpty();
        assertThat(presenter.views()).hasSize(2);
    }

    @Test
    void start_ShouldShowOnlyAvailableChoicesAndConfirmThroughTheVisibleIndex() {
        DialogueChoice hidden = new DialogueChoice("Hidden", null, QuestId.of("hidden_quest"), null,
                DialogueAction.ACCEPT_QUEST, List.of(new QuestCondition(QuestId.of("gate"), QuestStatus.COMPLETED)));
        DialogueChoice visible = new DialogueChoice("Accept", null, QuestId.of("visible_quest"), null,
                DialogueAction.ACCEPT_QUEST, List.of());
        givenDialogue(hidden, visible);

        service.start(PLAYER, NPC, NONE);
        service.handleInput(PLAYER, JUMP);

        assertThat(presenter.views().getFirst().choiceTexts()).containsExactly("Accept");
        verify(quests).acceptFromDialogue(PLAYER, QuestId.of("visible_quest"));
        verify(quests, never()).acceptFromDialogue(PLAYER, QuestId.of("hidden_quest"));
    }

    @Test
    void endCurrent_ShouldCloseTheSessionAndReleaseTheLockOnlyOnce() {
        givenDialogue(close("A"));
        service.start(PLAYER, NPC, NONE);

        service.endCurrent(PLAYER);
        service.endCurrent(PLAYER);

        assertThat(presenter.closedSessions()).hasSize(1);
        assertThat(service.isActive(PLAYER)).isFalse();
    }

    @Test
    void handleInput_ShouldIgnoreSneakAfterTheConversationEnded() {
        givenDialogue(close("A"));
        service.start(PLAYER, NPC, NONE);
        service.endCurrent(PLAYER);

        service.handleInput(PLAYER, SNEAK);

        assertThat(presenter.views()).hasSize(1);
    }
}
