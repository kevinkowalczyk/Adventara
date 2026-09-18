package de.htwsaar.stl.questplugin.debug.bukkit;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.debug.PlayerDebugLogger;
import de.htwsaar.stl.questplugin.debug.PlayerLoggingMode;
import de.htwsaar.stl.questplugin.minecraft.VaultHook;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class DebugCommand implements CommandHolder {

    private final PlayerDebugLogger playerDebugLogger;
    private final VaultHook vaultHook;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("playerdebug")
                .requires(cmd ->
                        vaultHook.hasPermission()
                                && vaultHook.getPermission().has(
                                cmd.getSender(),
                                "myplugin.debug.set"
                        )
                ).then(
                        Commands.argument("mode", StringArgumentType.word())
                                .suggests(this::getSuggestionsForMode)
                                .executes(this::setDebugMode)
                                .then(
                                        Commands.argument("player", StringArgumentType.word())
                                                .suggests(this::getSuggestionsForPlayers)
                                                .executes(this::interactWithPlayer)
                                )
                )
                .build();
    }

    private CompletableFuture<Suggestions> getSuggestionsForMode(
            CommandContext<CommandSourceStack> context
            , SuggestionsBuilder builder
    ) {
        List<String> matches = new ArrayList<>();
        List<String> suggestions = List.of(
                PlayerLoggingMode.OFF.name(),
                PlayerLoggingMode.ALL.name(),
                PlayerLoggingMode.SELECTED.name(),
                "add",
                "remove"
        );

        StringUtil.copyPartialMatches(
                builder.getRemaining(),
                suggestions,
                matches
        );

        matches.forEach(builder::suggest);

        return builder.buildFuture();
    }

    private CompletableFuture<Suggestions> getSuggestionsForPlayers(
            CommandContext<CommandSourceStack> ctx,
            SuggestionsBuilder builder
    ) {

        List<String> matches = new ArrayList<>();

        StringUtil.copyPartialMatches(
                builder.getRemaining(),
                Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(),
                matches
        );

        matches.forEach(builder::suggest);

        return builder.buildFuture();
    }

    private int setDebugMode(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        String mode = StringArgumentType.getString(ctx, "mode");

        PlayerLoggingMode logMode;

        try {
            logMode = PlayerLoggingMode.valueOf(mode.toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(Component.text("Invalid Mode: " + mode, NamedTextColor.RED));
            return 0;
        }

        playerDebugLogger.setMode(logMode);

        sender.sendMessage(
                Component.text("Successfully set logging to: " + mode, NamedTextColor.GREEN)
        );

        return Command.SINGLE_SUCCESS;
    }

    private int interactWithPlayer(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        String mode = StringArgumentType.getString(ctx, "mode");
        String playerName = StringArgumentType.getString(ctx, "player");

        Player player = Bukkit.getPlayer(playerName);

        if (player == null) {
            sender.sendMessage(Component.text("Player Not Found: " + playerName, NamedTextColor.RED));
            return 0;
        }

        if (mode.equalsIgnoreCase("add")) {
            playerDebugLogger.enable(player.getUniqueId());
            sender.sendMessage(
                    Component.text("Successfully enabled logging for " + playerName + "!", NamedTextColor.GREEN)
            );
            return Command.SINGLE_SUCCESS;
        } else if (mode.equalsIgnoreCase("remove")) {
            playerDebugLogger.disable(player.getUniqueId());
            sender.sendMessage(
                    Component.text("Successfully disabled logging for " + playerName + "!", NamedTextColor.GREEN)
            );
            return Command.SINGLE_SUCCESS;
        }

        return 0;
    }
}
