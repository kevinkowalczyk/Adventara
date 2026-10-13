package de.htwsaar.stl.adventara.skills.bukkit.menu.card;

import de.htwsaar.stl.adventara.bukkit.gui.lore.Lore;

/** One level on the road; ordinary past/future levels have no tooltip. */
public record SkillRoadTile(int level, String iconKey, Lore lore, boolean hidden, boolean glint) { }
