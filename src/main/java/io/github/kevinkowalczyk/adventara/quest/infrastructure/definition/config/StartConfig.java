package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/** Raw {@code start} block; a missing type means {@link StartType#JOURNAL}. */
@Getter @Setter
public class StartConfig {
    private StartType type;
    private String npc;
}
