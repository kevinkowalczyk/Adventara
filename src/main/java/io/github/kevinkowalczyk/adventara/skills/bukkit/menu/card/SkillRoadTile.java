package io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;

/** One level on the road; ordinary past/future levels have no tooltip. */
public record SkillRoadTile(int level, String iconKey, Lore lore, boolean hidden, boolean glint) { }
