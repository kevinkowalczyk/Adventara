package de.htwsaar.stl.questplugin.minecraft.commands.quests;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import de.htwsaar.stl.questplugin.minecraft.questmenu.QuestGuiController;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenQuestsMenuCommand implements CommandHolder {

    private final QuestGuiController controller;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("quests")
                .executes(this::openQuestsMenu)
                .build();
    }

    public int openQuestsMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            return 0;
        }

        controller.openMenu(player.getUniqueId());

        return Command.SINGLE_SUCCESS;
    }
}