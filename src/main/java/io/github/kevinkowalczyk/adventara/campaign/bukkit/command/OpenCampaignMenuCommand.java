package io.github.kevinkowalczyk.adventara.campaign.bukkit.command;

import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandHolder;
import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.CampaignMenuController;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenCampaignMenuCommand implements CommandHolder {

    private final CampaignMenuController controller;
    private final PlatformTaskScheduler taskScheduler;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("campaigns")
                .executes(this::openCampaignMenu)
                .build();
    }

    private int openCampaignMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            CommandReplies.error(sender, "Only players can open menus.");
            return 0;
        }

        UUID playerId = player.getUniqueId();
        taskScheduler.executeForPlayer(playerId, () -> controller.openOverview(player, null));

        return Command.SINGLE_SUCCESS;
    }
}
