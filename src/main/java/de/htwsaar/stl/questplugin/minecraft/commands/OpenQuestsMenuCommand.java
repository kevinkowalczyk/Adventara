package de.htwsaar.stl.questplugin.minecraft.commands;

import com.google.common.eventbus.EventBus;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.menu.QuestGuiMenu;
import de.htwsaar.stl.questplugin.service.progress.QuestProgressService;
import de.htwsaar.stl.questplugin.service.quest.QuestService;
import de.htwsaar.stl.questplugin.service.status.QuestStatusService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OpenQuestsMenuCommand implements CommandHolder {

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final EventBus eventBus;
    private final QuestProgressService questProgressService;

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

        QuestGuiMenu menu = new QuestGuiMenu(
                player.getUniqueId(),
                eventBus,
                questProgressService
                );

        menu.open();
        return Command.SINGLE_SUCCESS;
    }
}