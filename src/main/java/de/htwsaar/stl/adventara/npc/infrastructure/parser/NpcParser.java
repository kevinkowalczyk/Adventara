package de.htwsaar.stl.adventara.npc.infrastructure.parser;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;

import java.io.InputStream;
import java.util.List;

public interface NpcParser {
    List<NpcDefinition> parse(InputStream is);
}
