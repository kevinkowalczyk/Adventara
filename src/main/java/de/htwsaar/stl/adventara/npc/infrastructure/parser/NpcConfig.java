package de.htwsaar.stl.adventara.npc.infrastructure.parser;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class NpcConfig {

    private List<NpcDefinition> npcs;

}