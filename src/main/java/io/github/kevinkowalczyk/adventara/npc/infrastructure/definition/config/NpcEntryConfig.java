package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Raw, unvalidated NPC entry as bound by SnakeYAML. */
@Getter
@Setter
public class NpcEntryConfig {
    private String id;
    private String displayName;
    private List<String> dialogues;
    private String world;
    private double x;
    private double y;
    private double z;
    private double yaw;
}
