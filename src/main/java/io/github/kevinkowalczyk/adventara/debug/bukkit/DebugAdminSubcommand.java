package io.github.kevinkowalczyk.adventara.debug.bukkit;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraPermissions;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraSubcommand;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import io.github.kevinkowalczyk.adventara.debug.PlayerDebugLogger;
import io.github.kevinkowalczyk.adventara.debug.PlayerLoggingMode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * {@code /adventara admin debug off|all|selected} sets the scope of the player debug log;
 * {@code add|remove <player>} manages the players of the selected scope.
 */
@Component
@RequiredArgsConstructor
public class DebugAdminSubcommand implements AdventaraSubcommand {

    static final String USAGE = "/adventara admin debug <off|all|selected|add <player>|remove <player>>";

    private final PlayerDebugLogger playerDebugLogger;

    @Override
    public Scope scope() {
        return Scope.ADMIN;
    }

    @Override
    public String usage() {
        return "debug <off|all|selected|add|remove> – control the player debug log";
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> node() {
        LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("debug")
                .requires(AdventaraPermissions.has(AdventaraPermissions.DEBUG))
                .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE));
        for (PlayerLoggingMode mode : PlayerLoggingMode.values()) {
            node.then(Commands.literal(mode.name().toLowerCase(Locale.ROOT)).executes(context -> setMode(context, mode)));
        }
        return node
                .then(selection("add", true))
                .then(selection("remove", false));
    }

    private LiteralArgumentBuilder<CommandSourceStack> selection(String literal, boolean enable) {
        return Commands.literal(literal)
                .executes(context -> CommandReplies.usage(context.getSource().getSender(),
                        "/adventara admin debug " + literal + " <player>"))
                .then(CommandReplies.playerArgument().executes(context -> select(context, enable)));
    }

    private int setMode(CommandContext<CommandSourceStack> context, PlayerLoggingMode mode) {
        playerDebugLogger.setMode(mode);
        CommandReplies.success(context.getSource().getSender(), switch (mode) {
            case OFF -> "Player debug logging is off.";
            case ALL -> "Player debug logging is on for all players.";
            case SELECTED -> "Player debug logging is limited to selected players.";
        });
        return Command.SINGLE_SUCCESS;
    }

    private int select(CommandContext<CommandSourceStack> context, boolean enable) {
        return CommandReplies.onlinePlayer(context).map(player -> {
            if (enable) {
                playerDebugLogger.enable(player.getUniqueId());
            } else {
                playerDebugLogger.disable(player.getUniqueId());
            }
            CommandReplies.success(context.getSource().getSender(), (enable ? "Added " : "Removed ")
                    + player.getName() + (enable ? " to" : " from") + " the selected debug players.");
            return Command.SINGLE_SUCCESS;
        }).orElse(0);
    }
}
