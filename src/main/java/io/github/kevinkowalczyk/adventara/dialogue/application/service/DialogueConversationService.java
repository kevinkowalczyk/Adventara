package io.github.kevinkowalczyk.adventara.dialogue.application.service;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueView;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueStartResult;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.LockResult;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueConditionSource;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueMovementLock;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialoguePresenter;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueSelector;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueSession;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.InputTransition;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Runs NPC conversations: starting, navigating, confirming choices and ending. All platform
 * work (display, movement lock, quest menu) goes through outgoing ports; the live key state is
 * captured by the caller.
 */
@Service
public class DialogueConversationService
        implements DialogueConversationUseCase, DialogueSessionQuery {
    private final QuestInteractionUseCase questInteractions;
    private final DialogueDefinitionSource definitions;
    private final NpcCatalogQuery npcs;
    private final DialogueConditionSource conditions;
    private final DialoguePresenter presenter;
    private final DialogueMovementLock movementLock;
    private final NpcQuestMenuPort questMenu;
    private final DomainEventPublisher events;
    private final DialogueSelector selector = new DialogueSelector();
    private final Map<UUID, DialogueSession> sessions = new ConcurrentHashMap<>();

    public DialogueConversationService(
            QuestInteractionUseCase questInteractions,
            DialogueDefinitionSource definitions,
            NpcCatalogQuery npcs,
            DialogueConditionSource conditions,
            DialoguePresenter presenter,
            DialogueMovementLock movementLock,
            NpcQuestMenuPort questMenu,
            DomainEventPublisher events
    ) {
        this.questInteractions = questInteractions;
        this.definitions = definitions;
        this.npcs = npcs;
        this.conditions = conditions;
        this.presenter = presenter;
        this.movementLock = movementLock;
        this.questMenu = questMenu;
        this.events = events;
    }

    @Override
    public DialogueStartResult start(UUID player, NpcId npcId, DialogueInput heldInput) {
        List<Dialogue> candidates = definitions.findByNpcId(npcId);
        if (candidates.isEmpty()) {
            return DialogueStartResult.NO_DIALOGUE;
        }
        var context = conditions.snapshot(player);
        Dialogue dialogue = selector.select(context, candidates).orElse(null);
        if (dialogue == null) {
            return DialogueStartResult.NO_DIALOGUE;
        }
        endCurrent(player);
        LockResult lock = movementLock.lock(player);
        if (lock == LockResult.PLAYER_UNAVAILABLE) {
            return DialogueStartResult.BLOCKED;
        }
        if (lock == LockResult.REFUSED) {
            presenter.cannotStart(player);
            return DialogueStartResult.BLOCKED;
        }
        DialogueNode visibleStart = selector.visibleNode(context, dialogue.nodes().get(dialogue.start()));
        String speakerName = npcs.displayNameOf(npcId);
        DialogueSession session = DialogueSession.begin(
                UUID.randomUUID(), npcId, speakerName, dialogue, visibleStart, heldInput);
        sessions.put(player, session);
        show(player, session);
        return DialogueStartResult.STARTED;
    }

    @Override
    public void handleInput(UUID player, DialogueInput input) {
        DialogueSession session = sessions.get(player);
        if (session == null || !movementLock.isLocked(player)) {
            return;
        }
        InputTransition transition = session.transition(input);
        sessions.put(player, session.withInput(input));
        switch (transition) {
            case LEAVE -> endCurrent(player);
            case CONFIRM -> confirmCurrent(player);
            case MOVE_UP -> navigate(player, -1);
            case MOVE_DOWN -> navigate(player, 1);
            case NONE -> { }
        }
    }

    @Override
    public void endCurrent(UUID player) {
        DialogueSession session = sessions.get(player);
        if (session != null) {
            end(player, session.id());
        }
    }

    @Override
    public boolean isActive(UUID player) {
        return sessions.containsKey(player);
    }

    private void confirmCurrent(UUID player) {
        DialogueSession session = sessions.get(player);
        if (session == null) {
            return;
        }
        if (session.visibleNode().choices().isEmpty()) {
            endCurrent(player);
            return;
        }
        choose(player, session.id(), session.revision(), session.selectedIndex());
    }

    private void navigate(UUID player, int direction) {
        DialogueSession session = sessions.get(player);
        if (session == null || !movementLock.isLocked(player)) {
            return;
        }
        if (session.visibleNode().choices().isEmpty()) {
            return;
        }
        DialogueSession updated = session.withSelection(session.selectionAfter(direction));
        sessions.put(player, updated);
        show(player, updated);
    }

    private void choose(UUID player, UUID sessionId, int revision, int choiceIndex) {
        DialogueSession session = sessions.get(player);
        if (!matches(session, sessionId) || session.revision() != revision) {
            return;
        }
        List<DialogueChoice> shown = session.visibleNode().choices();
        if (choiceIndex < 0 || choiceIndex >= shown.size()) {
            return;
        }
        DialogueChoice choice = shown.get(choiceIndex);
        // Player progress may have changed since these choices were displayed.
        DialogueNode current = session.dialogue().nodes().get(session.nodeKey());
        DialogueNode refreshed = selector.visibleNode(conditions.snapshot(player), current);
        if (!refreshed.choices().contains(choice)) {
            int selected = Math.clamp(refreshed.choices().size() - 1, 0, choiceIndex);
            DialogueSession updated = session.withVisibleNode(refreshed, selected);
            sessions.put(player, updated);
            show(player, updated);
            return;
        }
        if (choice.next() != null) {
            DialogueNode next = selector.visibleNode(
                    conditions.snapshot(player), session.dialogue().nodes().get(choice.next()));
            DialogueSession moved = session.atNode(choice.next(), next);
            sessions.put(player, moved);
            show(player, moved);
            return;
        }
        complete(player, session, choice);
    }

    private void complete(UUID player, DialogueSession session, DialogueChoice choice) {
        // Release movement restrictions before opening a menu or changing quest state.
        end(player, session.id());
        if (choice.action() == DialogueAction.OPEN_QUESTS) {
            questMenu.open(player, session.npcId(), session.speakerName());
        }
        if (choice.action() == DialogueAction.ACCEPT_QUEST) {
            questInteractions.acceptFromDialogue(player, choice.quest());
        }
        if (choice.action() == DialogueAction.START_ENCOUNTER) {
            events.publish(new EncounterStartRequestedEvent(
                    player, session.npcId(), choice.encounter()));
        }
    }

    private void end(UUID player, UUID sessionId) {
        DialogueSession session = sessions.get(player);
        if (matches(session, sessionId)) {
            sessions.remove(player);
            presenter.close(player, sessionId);
            movementLock.unlock(player);
        }
    }

    private void show(UUID player, DialogueSession session) {
        DialogueNode node = session.visibleNode();
        presenter.show(player, new DialogueView(
                session.speakerName(),
                node.text(),
                node.choices().stream().map(DialogueChoice::text).toList(),
                session.selectedIndex()));
    }

    private static boolean matches(DialogueSession session, UUID sessionId) {
        return session != null && session.id().equals(sessionId);
    }
}
