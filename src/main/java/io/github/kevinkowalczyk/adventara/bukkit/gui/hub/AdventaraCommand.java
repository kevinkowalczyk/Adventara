package io.github.kevinkowalczyk.adventara.bukkit.gui.hub;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraSubcommand;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandHolder;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

/**
 * {@code /adventara} (alias {@code /adv}): opens the hub without arguments, lists the available
 * commands with {@code help} and collects the feature subcommands, admin ones under {@code admin}.
 */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class AdventaraCommand implements CommandHolder {

    static final String NAME = "adventara";

    private final MenuNavigator navigator;
    private final PlatformTaskScheduler taskScheduler;
    private final List<AdventaraSubcommand> subcommands;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        List<Entry> player = entries(AdventaraSubcommand.Scope.PLAYER);
        List<Entry> admin = entries(AdventaraSubcommand.Scope.ADMIN);

        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(NAME)
                .executes(this::openHub)
                .then(Commands.literal("help").executes(context -> help(context, player, admin)));
        player.forEach(entry -> root.then(entry.node()));

        LiteralArgumentBuilder<CommandSourceStack> adminNode = Commands.literal("admin")
                .requires(source -> admin.stream().anyMatch(entry -> entry.node().canUse(source)))
                .executes(context -> adminHelp(context, admin));
        admin.forEach(entry -> adminNode.then(entry.node()));
        return root.then(adminNode).build();
    }

    @Override
    public Collection<String> aliases() {
        return List.of("adv");
    }

    private List<Entry> entries(AdventaraSubcommand.Scope scope) {
        return subcommands.stream()
                .filter(subcommand -> subcommand.scope() == scope)
                .map(subcommand -> new Entry(subcommand.node().build(), subcommand.usage()))
                .sorted(Comparator.comparing(entry -> entry.node().getLiteral()))
                .toList();
    }

    private int openHub(CommandContext<CommandSourceStack> context) {
        return CommandReplies.requirePlayer(context.getSource()).map(player -> {
            UUID playerId = player.getUniqueId();
            taskScheduler.executeForPlayer(playerId, () -> navigator.open(playerId, MenuTarget.HUB));
            return Command.SINGLE_SUCCESS;
        }).orElse(0);
    }

    private static int help(CommandContext<CommandSourceStack> context, List<Entry> player, List<Entry> admin) {
        CommandSender sender = context.getSource().getSender();
        heading(sender, "Adventara commands");
        line(sender, "/" + NAME, "open the main menu");
        line(sender, "/quests, /campaigns, /skills, /achievements", "open a menu directly");
        line(sender, "/ability <ability>", "activate an unlocked ability");
        player.forEach(entry -> line(sender, "/" + NAME + " " + entry.usage(), null));
        if (admin.stream().anyMatch(entry -> entry.node().canUse(context.getSource()))) {
            line(sender, "/" + NAME + " admin", "list the admin commands");
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int adminHelp(CommandContext<CommandSourceStack> context, List<Entry> admin) {
        CommandSender sender = context.getSource().getSender();
        heading(sender, "Adventara admin commands");
        admin.stream().filter(entry -> entry.node().canUse(context.getSource()))
                .forEach(entry -> line(sender, "/" + NAME + " admin " + entry.usage(), null));
        return Command.SINGLE_SUCCESS;
    }

    private static void heading(CommandSender sender, String text) {
        sender.sendMessage(Component.text(text, NamedTextColor.GOLD));
    }

    /** @param description shown after a dash; usages of subcommands already include it */
    private static void line(CommandSender sender, String command, String description) {
        Component line = Component.text(" " + command, NamedTextColor.WHITE);
        if (description != null) {
            line = line.append(Component.text(" – " + description, NamedTextColor.GRAY));
        }
        sender.sendMessage(line);
    }

    private record Entry(LiteralCommandNode<CommandSourceStack> node, String usage) {
    }
}
