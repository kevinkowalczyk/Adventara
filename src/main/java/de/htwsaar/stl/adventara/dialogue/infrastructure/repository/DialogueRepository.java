package de.htwsaar.stl.adventara.dialogue.infrastructure.repository;

import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;

import java.util.List;
import java.util.Optional;

public interface DialogueRepository {

    List<Dialogue> findByNpcId(String npcId);

    Optional<Dialogue> find(String dialogueId);
}
