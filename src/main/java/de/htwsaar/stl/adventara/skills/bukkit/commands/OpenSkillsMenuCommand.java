package de.htwsaar.stl.adventara.skills.bukkit.commands;

import de.htwsaar.stl.adventara.bukkit.commands.CommandReplies;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillMenuController;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenSkillsMenuCommand implements CommandHolder {

    private final SkillMenuController controller;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("skills")
                .executes(this::openSkillsMenu)
                .build();
    }

    public int openSkillsMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            CommandReplies.error(sender, "Only players can open menus.");
            return 0;
        }

        controller.open(player.getUniqueId());

        return Command.SINGLE_SUCCESS;
    }
}
