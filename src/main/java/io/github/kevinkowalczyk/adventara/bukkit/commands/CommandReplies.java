package io.github.kevinkowalczyk.adventara.bukkit.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Consistent chat replies, player arguments and suggestions for all Adventara commands. */
public final class CommandReplies {

    public static final String PLAYER_ARGUMENT = "player";

    private CommandReplies() {
    }

    public static void success(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.GREEN));
    }

    public static void info(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.GRAY));
    }

    public static void error(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.RED));
    }

    /** @return 0, so commands can {@code return usage(...)} */
    public static int usage(CommandSender sender, String usage) {
        sender.sendMessage(Component.text("Usage: ", NamedTextColor.GRAY)
                .append(Component.text(usage, NamedTextColor.WHITE)));
        return 0;
    }

    /** @return the executing player, or empty after telling other senders that only players can do this */
    public static Optional<Player> requirePlayer(CommandSourceStack source) {
        if (source.getExecutor() instanceof Player player) {
            return Optional.of(player);
        }
        if (source.getSender() instanceof Player player) {
            return Optional.of(player);
        }
        error(source.getSender(), "Only players can use this command.");
        return Optional.empty();
    }

    /** A player name argument that suggests online players. */
    public static RequiredArgumentBuilder<CommandSourceStack, String> playerArgument() {
        return Commands.argument(PLAYER_ARGUMENT, StringArgumentType.word())
                .suggests((context, builder) -> suggest(builder,
                        Bukkit.getOnlinePlayers().stream().map(Player::getName).toList()));
    }

    /** @return the online player named in {@link #PLAYER_ARGUMENT}, or empty after an error reply */
    public static Optional<Player> onlinePlayer(CommandContext<CommandSourceStack> context) {
        String name = StringArgumentType.getString(context, PLAYER_ARGUMENT);
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            error(context.getSource().getSender(), "Player " + name + " is not online.");
        }
        return Optional.ofNullable(player);
    }

    /** Suggests the values that start with the typed text, ignoring case. */
    public static CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder, Collection<String> values) {
        String typed = builder.getRemainingLowerCase();
        values.stream()
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(typed))
                .sorted()
                .forEach(builder::suggest);
        return builder.buildFuture();
    }
}
