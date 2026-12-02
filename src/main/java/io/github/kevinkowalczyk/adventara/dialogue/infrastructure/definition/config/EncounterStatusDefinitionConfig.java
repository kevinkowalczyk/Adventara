package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/** Raw encounter condition values retained until dialogue validation succeeds. */
@Getter
@Setter
public class EncounterStatusDefinitionConfig {
    private String id;
    private String status;
}
