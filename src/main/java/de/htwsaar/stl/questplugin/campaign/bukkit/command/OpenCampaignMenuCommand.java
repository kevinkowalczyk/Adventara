package de.htwsaar.stl.questplugin.campaign.bukkit.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.CampaignGuiController;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenCampaignMenuCommand implements CommandHolder {

    private final CampaignGuiController controller;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("campaigns")
                .executes(this::openCampaignMenu)
                .build();
    }

    private int openCampaignMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            return 0;
        }

        controller.openMenu(player.getUniqueId());

        return Command.SINGLE_SUCCESS;
    }
}