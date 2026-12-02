package io.github.kevinkowalczyk.adventara.achievement.bukkit;

import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandHolder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementCommand implements CommandHolder {
    private final AchievementMenuController menuController;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("achievements").executes(this::openMenu).build();
    }

    public int openMenu(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();

        if (!(sender instanceof Player player)) {
            CommandReplies.error(sender, "Only players can open menus.");
            return 0;
        }

        menuController.open(player.getUniqueId());

        return Command.SINGLE_SUCCESS;
    }
}