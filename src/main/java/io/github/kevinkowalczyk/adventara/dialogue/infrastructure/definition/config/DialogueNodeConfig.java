package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter @Setter
public class DialogueNodeConfig {

    private String text;
    private List<DialogueChoiceConfig> choices = new ArrayList<>();

}
