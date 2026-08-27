package de.htwsaar.stl.questplugin.minecraft.commands.abilities;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiController;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenSkillsMenuCommand implements CommandHolder {

    private final SkillGuiController controller;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("skills")
                .executes(this::openSkillsMenu)
                .build();
    }

    public int openSkillsMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            return 0;
        }

        controller.openMenu(player.getUniqueId());

        return Command.SINGLE_SUCCESS;
    }
}
