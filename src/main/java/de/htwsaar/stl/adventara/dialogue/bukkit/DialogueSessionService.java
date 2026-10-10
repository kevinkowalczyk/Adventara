package de.htwsaar.stl.adventara.dialogue.bukkit;

import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.service.DialogueService;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.infrastructure.repository.DialogueRepository;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiController;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Service;

@Service
public class DialogueSessionService {

    private final QuestLifecycleService questLifecycleService;
    private final DialogueRepository dialogueRepository;
    private final NpcRepository npcRepository;
    private final PlayerDialogue display;
    private final DialogueFreezeManager freezeManager;
    private final NpcQuestGuiController questMenu;
    private final DialogueService dialogueService;
    private final DomainEventPublisher eventPublisher;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    public DialogueSessionService(
            QuestLifecycleService questLifecycleService,
            DialogueRepository dialogueRepository,
            NpcRepository npcRepository,
            PlayerDialogue display,
            DialogueFreezeManager freezeManager,
            NpcQuestGuiController questMenu,
            DialogueService dialogueService,
            DomainEventPublisher eventPublisher
    ) {
        this.questLifecycleService = questLifecycleService;
        this.dialogueRepository = dialogueRepository;
        this.npcRepository = npcRepository;
        this.display = display;
        this.freezeManager = freezeManager;
        this.questMenu = questMenu;
        this.dialogueService = dialogueService;
        this.eventPublisher = eventPublisher;
    }

    /** Returns false when this NPC has no dialogue, so the caller can open the quest menu. */
    public boolean start(UUID playerId, String npcId) {
        List<Dialogue> dialogues = dialogueRepository.findByNpcId(npcId);

        if (dialogues.isEmpty()) {
            return false;
        }

        Dialogue dialogue = dialogueService.getPlayerDialogue(playerId, dialogues).orElse(null);

        if (dialogue == null) {
            return false;
        }

        endCurrent(playerId);
        Player player = Bukkit.getPlayer(playerId);

        if (player == null) {
            return true;
        }

        DialogueNode visibleNode = availableNode(playerId, dialogue.nodes().get(dialogue.start()));
        if (!freezeManager.freeze(player)) {
            player.sendMessage(Component.text("Cannot start a dialogue right now.", NamedTextColor.RED));
            return true;
        }

        String speakerName = npcRepository.find(npcId)
                .map(NpcDefinition::getDisplayName)
                .filter(name -> !name.isBlank())
                .orElse(npcId);

        Input heldInput = player.getCurrentInput();
        Session session = new Session(
                UUID.randomUUID(),
                npcId,
                speakerName,
                dialogue,
                dialogue.start(),
                visibleNode,
                0,
                0,
                heldInput.isForward(),
                heldInput.isBackward(),
                heldInput.isJump(),
                heldInput.isSneak()
        );
        sessions.put(playerId, session);
        show(playerId, session);
        return true;
    }

    public void choose(UUID playerId, UUID sessionId, int revision, int choiceIndex) {
        Session session = sessions.get(playerId);

        if (!matches(session, sessionId) || session.revision() != revision) {
            return;
        }

        DialogueChoice choice = visibleChoice(session, choiceIndex);
        if (choice == null) {
            return;
        }

        // Player progress may have changed since these choices were displayed.
        DialogueNode currentNode = session.dialogue().nodes().get(session.nodeKey());
        DialogueNode refreshedNode = availableNode(playerId, currentNode);

        if (!refreshedNode.choices().contains(choice)) {
            refreshChoices(playerId, session, refreshedNode, choiceIndex);
            return;
        }

        if (choice.next() != null) {
            advanceToNode(playerId, session, choice.next());
            return;
        }

        completeWithAction(playerId, session, choice);
    }

    private DialogueChoice visibleChoice(Session session, int choiceIndex) {
        List<DialogueChoice> choices = session.visibleNode().choices();
        return choiceIndex >= 0 && choiceIndex < choices.size() ? choices.get(choiceIndex) : null;
    }

    private void refreshChoices(UUID playerId, Session session, DialogueNode refreshedNode, int choiceIndex) {
        int selectedIndex = Math.clamp(refreshedNode.choices().size() - 1, 0, choiceIndex);
        Session refreshed = session.withVisibleNode(refreshedNode, selectedIndex);
        sessions.put(playerId, refreshed);
        show(playerId, refreshed);
    }

    private void advanceToNode(UUID playerId, Session session, String nodeKey) {
        DialogueNode nextNode = availableNode(playerId, session.dialogue().nodes().get(nodeKey));
        Session next = session.atNode(nodeKey, nextNode);
        sessions.put(playerId, next);
        show(playerId, next);
    }

    private void completeWithAction(UUID playerId, Session session, DialogueChoice choice) {
        // Release movement restrictions before opening a menu or changing quest state.
        end(playerId, session.id());

        if (choice.action() == DialogueAction.OPEN_QUESTS) {
            questMenu.openMenu(playerId, session.npcId(),
                    Component.text(session.speakerName() + " Menu"));
        }

        if (choice.action() == DialogueAction.ACCEPT_QUEST) {
            questLifecycleService.acceptQuestFromDialogue(playerId, choice.quest());
        }

        if (choice.action() == DialogueAction.START_ENCOUNTER) {
            eventPublisher.publish(
                    new EncounterStartRequestedEvent(playerId, session.npcId(), choice.encounter()));
        }
    }

    public void end(UUID playerId, UUID sessionId) {
        Session session = sessions.get(playerId);

        if (matches(session, sessionId)) {
            sessions.remove(playerId);
            display.close(playerId, sessionId);
            freezeManager.unfreeze(playerId);
        }
    }

    public void endCurrent(UUID playerId) {
        Session session = sessions.get(playerId);
        if (session != null) {
            end(playerId, session.id());
        }
    }

    public boolean isActive(UUID playerId) {
        return sessions.containsKey(playerId);
    }

    public void handleInput(
            UUID playerId, 
            boolean forward, 
            boolean backward,
            boolean jump, 
            boolean sneak
    ) {
        Session session = sessions.get(playerId);
        if (session == null || !freezeManager.isFrozen(playerId)) {
            return;
        }

        boolean moveUp = forward && !session.forwardPressed();
        boolean moveDown = backward && !session.backwardPressed();
        boolean confirm = jump && !session.jumpPressed();
        boolean leave = sneak && !session.sneakPressed();

        sessions.put(playerId, session.withInput(forward, backward, jump, sneak));

        if (leave) {
            endCurrent(playerId);
            return;
        }

        if (confirm) {
            confirmCurrent(playerId);
            return;
        }
        if (moveUp != moveDown) {
            navigate(playerId, moveUp ? -1 : 1);
        }
    }

    private void confirmCurrent(UUID playerId) {
        Session session = sessions.get(playerId);
        
        if (session == null) {
            return;
        }
        
        if (session.visibleNode().choices().isEmpty()) {
            endCurrent(playerId);
            return;
        }

        choose(playerId, session.id(), session.revision(), session.selectedIndex());
    }

    public void navigate(UUID playerId, int direction) {
        Session session = sessions.get(playerId);

        if (session == null || !freezeManager.isFrozen(playerId)) {
            return;
        }

        DialogueNode visibleNode = session.visibleNode();

        if (visibleNode.choices().isEmpty()) {
            return;
        }

        int selectedIndex = Math.floorMod(session.selectedIndex() + direction, visibleNode.choices().size());
        Session updated = session.withSelection(selectedIndex);
        sessions.put(playerId, updated);
        show(playerId, updated);
    }

    private void show(UUID playerId, Session session) {
        display.showNode(
                playerId,
                session.speakerName(),
                session.visibleNode(),
                session.selectedIndex()
        );
    }

    private DialogueNode availableNode(UUID playerId, DialogueNode node) {
        return new DialogueNode(node.text(), dialogueService.getPlayerChoices(playerId, node));
    }

    private boolean matches(Session session, UUID sessionId) {
        return session != null && session.id().equals(sessionId);
    }

    private record Session(UUID id, String npcId, String speakerName,
                           Dialogue dialogue, String nodeKey, DialogueNode visibleNode,
                           int revision, int selectedIndex,
                           boolean forwardPressed, boolean backwardPressed,
                           boolean jumpPressed, boolean sneakPressed) {

        Session withInput(boolean forward, boolean backward, boolean jump, boolean sneak) {
            return new Session(id, npcId, speakerName, dialogue, nodeKey, visibleNode,
                    revision, selectedIndex, forward, backward, jump, sneak);
        }

        Session withSelection(int index) {
            return new Session(id, npcId, speakerName, dialogue, nodeKey, visibleNode,
                    revision, index, forwardPressed, backwardPressed, jumpPressed, sneakPressed);
        }

        Session withVisibleNode(DialogueNode node, int index) {
            return new Session(id, npcId, speakerName, dialogue, nodeKey, node,
                    revision, index, forwardPressed, backwardPressed, jumpPressed, sneakPressed);
        }

        Session atNode(String key, DialogueNode node) {
            return new Session(id, npcId, speakerName, dialogue, key, node,
                    revision + 1, 0, forwardPressed, backwardPressed, jumpPressed, sneakPressed);
        }
    }
}
