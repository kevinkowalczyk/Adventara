package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Raw content of {@code npcs.yml} as bound by SnakeYAML. */
@Getter
@Setter
public class NpcFileConfig {
    private List<NpcEntryConfig> npcs;
}
