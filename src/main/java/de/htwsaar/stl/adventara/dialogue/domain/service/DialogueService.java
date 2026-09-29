package de.htwsaar.stl.adventara.dialogue.domain.service;

import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;

import java.util.List;
import java.util.UUID;

public interface DialogueService {

    List<DialogueChoice> getPlayerChoices(UUID playerId, DialogueNode node);

}
