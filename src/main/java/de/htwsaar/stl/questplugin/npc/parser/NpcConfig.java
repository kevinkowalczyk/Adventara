package de.htwsaar.stl.questplugin.npc.parser;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class NpcConfig {

    private List<NpcDefinition> npcs;

}