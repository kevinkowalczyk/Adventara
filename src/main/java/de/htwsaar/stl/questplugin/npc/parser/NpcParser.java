package de.htwsaar.stl.questplugin.npc.parser;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;

import java.io.InputStream;
import java.util.List;

public interface NpcParser {
    List<NpcDefinition> parse(InputStream is);
}
