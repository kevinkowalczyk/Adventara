package io.github.kevinkowalczyk.adventara.bukkit.commands;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.function.Predicate;

/** Permission nodes of the admin commands; all default to operators (see plugin.yml). */
public final class AdventaraPermissions {

    public static final String ADMIN = "adventara.admin";
    public static final String QUEST = ADMIN + ".quest";
    public static final String SKILL = ADMIN + ".skill";
    public static final String TARGETS = ADMIN + ".targets";
    public static final String DEBUG = ADMIN + ".debug";

    private AdventaraPermissions() {
    }

    /** @return a brigadier requirement; Bukkit permissions work for operators, the console and permission plugins */
    public static Predicate<CommandSourceStack> has(String permission) {
        return source -> source.getSender().hasPermission(permission);
    }
}
