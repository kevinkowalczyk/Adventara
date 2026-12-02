package io.github.kevinkowalczyk.adventara.bukkit.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;

/**
 * A subcommand of {@code /adventara}. Features contribute subcommands as Spring beans, so the
 * root command does not know them; admin subcommands appear under {@code /adventara admin}.
 */
public interface AdventaraSubcommand {

    enum Scope { PLAYER, ADMIN }

    Scope scope();

    /**
     * @return the subcommand's literal; admin subcommands restrict it with their permission via
     *         {@code requires}, so it is hidden from players without access
     */
    LiteralArgumentBuilder<CommandSourceStack> node();

    /** @return one line for {@code /adventara help}, e.g. "quest <player> <quest> <status> – force a quest status" */
    String usage();
}
