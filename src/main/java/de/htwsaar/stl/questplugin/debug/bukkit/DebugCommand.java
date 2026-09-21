package de.htwsaar.stl.questplugin.debug.bukkit;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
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
                                "adventara.debug.set"
                        )
                )
                .then(Commands.literal(PlayerLoggingMode.OFF.name())
                        .executes(ctx -> setDebugMode(ctx, PlayerLoggingMode.OFF)))
                .then(Commands.literal(PlayerLoggingMode.ALL.name())
                        .executes(ctx -> setDebugMode(ctx, PlayerLoggingMode.ALL)))
                .then(Commands.literal(PlayerLoggingMode.SELECTED.name())
                        .executes(ctx -> setDebugMode(ctx, PlayerLoggingMode.SELECTED)))
                .then(playerSelectionCommand("add", true))
                .then(playerSelectionCommand("remove", false))
                .build();
    }

    private LiteralArgumentBuilder<CommandSourceStack> playerSelectionCommand(
            String action,
            boolean enable
    ) {
        return Commands.literal(action)
                .then(Commands.argument("player", StringArgumentType.word())
                        .suggests(this::getSuggestionsForPlayers)
                        .executes(ctx -> updatePlayerSelection(ctx, enable))
                );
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

    private int setDebugMode(
            CommandContext<CommandSourceStack> ctx,
            PlayerLoggingMode mode
    ) {
        CommandSender sender = ctx.getSource().getSender();

        playerDebugLogger.setMode(mode);
        sender.sendMessage(successMessageFor(mode));

        return Command.SINGLE_SUCCESS;
    }

    private Component successMessageFor(PlayerLoggingMode mode) {
        String message = switch (mode) {
            case OFF -> "Player debug logging is now disabled.";
            case ALL -> "Player debug logging is now enabled for all players.";
            case SELECTED -> "Player debug logging is now limited to selected players.";
        };

        return Component.text(message, NamedTextColor.GREEN);
    }

    private int updatePlayerSelection(
            CommandContext<CommandSourceStack> ctx,
            boolean enable
    ) {
        CommandSender sender = ctx.getSource().getSender();

        String playerName = StringArgumentType.getString(ctx, "player");

        Player player = Bukkit.getPlayer(playerName);

        if (player == null) {
            sender.sendMessage(Component.text(
                    "Player '" + playerName + "' is not online. Only online players can be selected.",
                    NamedTextColor.RED
            ));
            return 0;
        }

        if (enable) {
            playerDebugLogger.enable(player.getUniqueId());
        } else {
            playerDebugLogger.disable(player.getUniqueId());
        }

        String action = enable ? "enabled" : "disabled";
        sender.sendMessage(Component.text(
                "Player debug logging " + action + " for " + player.getName() + ".",
                NamedTextColor.GREEN
        ));

        return Command.SINGLE_SUCCESS;
    }
}
