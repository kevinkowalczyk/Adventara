package de.htwsaar.stl.adventara.npc.domain.model;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class NpcDefinition {

    private String id;
    private String displayName;
    private String dialogue;
    private String world;
    private double x;
    private double y;
    private double z;
    private double yaw;

}
