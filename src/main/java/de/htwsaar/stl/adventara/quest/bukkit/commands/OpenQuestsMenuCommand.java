package de.htwsaar.stl.adventara.quest.bukkit.commands;

import de.htwsaar.stl.adventara.bukkit.commands.CommandReplies;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuNavigator;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuTarget;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenQuestsMenuCommand implements CommandHolder {

    private final MenuNavigator navigator;
    private final PlatformTaskScheduler taskScheduler;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("quests")
                .executes(this::openQuestsMenu)
                .build();
    }

    public int openQuestsMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            CommandReplies.error(sender, "Only players can open menus.");
            return 0;
        }

        UUID playerId = player.getUniqueId();
        taskScheduler.executeForPlayer(playerId, () -> navigator.open(playerId, MenuTarget.JOURNAL));

        return Command.SINGLE_SUCCESS;
    }
}