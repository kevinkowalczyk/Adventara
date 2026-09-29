package de.htwsaar.stl.adventara.npc.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class NpcDefinition {

    private String id;
    private String displayName;
    private List<String> dialogues;
    private String world;
    private double x;
    private double y;
    private double z;
    private double yaw;

}
