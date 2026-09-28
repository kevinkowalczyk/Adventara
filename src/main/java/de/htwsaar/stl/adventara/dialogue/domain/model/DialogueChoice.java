package de.htwsaar.stl.adventara.dialogue.domain.model;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;

public record DialogueChoice(String text, String next, String quest, DialogueAction action) {}
