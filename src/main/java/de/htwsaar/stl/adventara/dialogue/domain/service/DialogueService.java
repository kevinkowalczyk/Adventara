package de.htwsaar.stl.adventara.dialogue.domain.service;

import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import java.util.Optional;

import java.util.List;
import java.util.UUID;

public interface DialogueService {

    List<DialogueChoice> getPlayerChoices(UUID playerId, DialogueNode node);

    Optional<Dialogue> getPlayerDialogue(UUID playerId, List<Dialogue> candidates);

}
