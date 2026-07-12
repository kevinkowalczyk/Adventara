package de.htwsaar.stl.questplugin.minecraft.commands;

import com.google.common.eventbus.EventBus;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.menu.QuestMenu;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenQuestsMenuCommand {

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final EventBus eventBus;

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

        player.sendRichMessage("QuestMenuCommand");
        new QuestMenu(player, eventBus);
        return Command.SINGLE_SUCCESS;
    }
}
