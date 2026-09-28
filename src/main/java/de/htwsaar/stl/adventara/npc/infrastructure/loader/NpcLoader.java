package de.htwsaar.stl.adventara.npc.infrastructure.loader;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;

import java.util.List;

public interface NpcLoader {

    List<NpcDefinition> loadAllNpcs();

}