package de.htwsaar.stl.questplugin.dialogue.bukkit;

import de.htwsaar.stl.questplugin.dialogue.domain.model.DialogueNode;

import java.util.UUID;

/** Displays a dialogue node without deciding which choice or action comes next. */
public interface PlayerDialogue {

    void showNode(UUID playerId, String speakerName, DialogueNode node, int selectedIndex);

    void close(UUID playerId, UUID sessionId);
}
