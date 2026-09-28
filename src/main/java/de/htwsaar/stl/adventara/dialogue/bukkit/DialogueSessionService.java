package de.htwsaar.stl.adventara.dialogue.bukkit;

import de.htwsaar.stl.adventara.dialogue.domain.AcceptanceResult;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.infrastructure.repository.DialogueRepository;
import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiController;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DialogueSessionService {

    private final QuestLifecycleService questLifecycleService;
    private final DialogueRepository dialogueRepository;
    private final NpcRepository npcRepository;
    private final PlayerDialogue display;
    private final DialogueFreezeManager freezeManager;
    private final NpcQuestGuiController questMenu;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public DialogueSessionService(
            QuestLifecycleService questLifecycleService,
            DialogueRepository dialogueRepository,
            NpcRepository npcRepository,
            PlayerDialogue display,
            DialogueFreezeManager freezeManager,
            NpcQuestGuiController questMenu
    ) {
        this.questLifecycleService = questLifecycleService;
        this.dialogueRepository = dialogueRepository;
        this.npcRepository = npcRepository;
        this.display = display;
        this.freezeManager = freezeManager;
        this.questMenu = questMenu;
    }

    /** Returns false when this NPC has no dialogue, so the caller can open the quest menu. */
    public boolean start(UUID playerId, String npcId) {
        List<Dialogue> dialogues = dialogueRepository.findByNpcId(npcId);

        if (dialogues.isEmpty()) {
            return false;
        }

        Dialogue dialogue = dialogues.getFirst();
        endCurrent(playerId);
        Player player = Bukkit.getPlayer(playerId);

        if (player == null || !freezeManager.freeze(player)) {
            if (player != null) {
                player.sendMessage(Component.text("Cannot start a dialogue right now.", NamedTextColor.RED));
            }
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

        DialogueNode node = session.dialogue().nodes().get(session.nodeKey());
        if (node == null || choiceIndex < 0 || choiceIndex >= node.choices().size()) {
            return;
        }

        DialogueChoice choice = node.choices().get(choiceIndex);

        if (choice.next() != null) {
            Session next = new Session(
                    session.id(),
                    session.npcId(),
                    session.speakerName(),
                    session.dialogue(),
                    choice.next(),
                    revision + 1,
                    0,
                    session.forwardPressed(),
                    session.backwardPressed(),
                    session.jumpPressed(),
                    session.sneakPressed()
            );
            sessions.put(playerId, next);
            show(playerId, next);
            return;
        }

        sessions.remove(playerId);
        display.close(playerId, sessionId);
        freezeManager.unfreeze(playerId);

        if (choice.action() == DialogueAction.OPEN_QUESTS) {
            questMenu.openMenu(playerId, session.npcId(),
                    Component.text(session.speakerName() + " Menu"));
        }

        if (choice.action() == DialogueAction.ACCEPT_QUEST) {
            questLifecycleService.acceptQuestFromDialogue(playerId, choice.quest());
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
        sessions.put(
                playerId, 
                new Session(
                        session.id(), 
                        session.npcId(), 
                        session.speakerName(), 
                        session.dialogue(), 
                        session.nodeKey(), 
                        session.revision(), 
                        session.selectedIndex(), 
                        forward, 
                        backward, 
                        jump, 
                        sneak
                )
        );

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
        
        DialogueNode node = session.dialogue().nodes().get(session.nodeKey());

        if (node == null || node.choices().isEmpty()) {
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

        DialogueNode node = session.dialogue().nodes().get(session.nodeKey());

        if (node == null || node.choices().isEmpty()) {
            return;
        }

        int selectedIndex = Math.floorMod(session.selectedIndex() + direction, node.choices().size());
        Session updated = new Session(
                session.id(),
                session.npcId(),
                session.speakerName(),
                session.dialogue(),
                session.nodeKey(),
                session.revision(),
                selectedIndex,
                session.forwardPressed(),
                session.backwardPressed(),
                session.jumpPressed(),
                session.sneakPressed()
        );
        sessions.put(playerId, updated);
        show(playerId, updated);
    }

    private void show(UUID playerId, Session session) {
        DialogueNode node = session.dialogue().nodes().get(session.nodeKey());
        display.showNode(
                playerId,
                session.speakerName(),
                node,
                session.selectedIndex()
        );
    }

    private boolean matches(Session session, UUID sessionId) {
        return session != null && session.id().equals(sessionId);
    }

    private record Session(UUID id, String npcId, String speakerName,
                           Dialogue dialogue, String nodeKey, int revision, int selectedIndex,
                           boolean forwardPressed, boolean backwardPressed,
                           boolean jumpPressed, boolean sneakPressed) {}
}
