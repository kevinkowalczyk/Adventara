package de.htwsaar.stl.questplugin.minecraft.commands;

import com.google.common.eventbus.EventBus;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.events.ChangeQuestStatusEvent;
import de.htwsaar.stl.questplugin.minecraft.menu.QuestMenu;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class QuestStatusCommand {

    private final EventBus eventBus;

    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("questsStatus")
                .then(Commands.argument("quest", StringArgumentType.string())
                .then(Commands.argument("status", StringArgumentType.string())
                .executes(this::changeQuestStatus)))
                .build();
    }

    private int changeQuestStatus(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            return 0;
        }

        String quest = StringArgumentType.getString(ctx, "quest");
        String status = StringArgumentType.getString(ctx, "status");
        try {
            QuestStatus questStatus = QuestStatus.valueOf(status);
            eventBus.post(new ChangeQuestStatusEvent(player.getUniqueId(), quest, questStatus));
        } catch (IllegalArgumentException e) {
            player.sendRichMessage("Illegal quest status");
        }
        return Command.SINGLE_SUCCESS;
    }
}
