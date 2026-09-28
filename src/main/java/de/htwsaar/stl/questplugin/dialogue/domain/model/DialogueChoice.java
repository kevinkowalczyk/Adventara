package de.htwsaar.stl.questplugin.dialogue.domain.model;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueAction;

public record DialogueChoice(String text, String next, String quest, DialogueAction action) {}
