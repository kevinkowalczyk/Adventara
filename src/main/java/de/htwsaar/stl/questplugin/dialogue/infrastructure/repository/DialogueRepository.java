package de.htwsaar.stl.questplugin.dialogue.infrastructure.repository;

import de.htwsaar.stl.questplugin.dialogue.domain.model.Dialogue;

import java.util.List;
import java.util.Optional;

public interface DialogueRepository {

    List<Dialogue> findByNpcId(String npcId);

    Optional<Dialogue> find(String dialogueId);
}
