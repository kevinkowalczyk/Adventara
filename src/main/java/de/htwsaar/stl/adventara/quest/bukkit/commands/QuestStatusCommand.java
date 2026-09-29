package de.htwsaar.stl.adventara.quest.bukkit.commands;

import com.google.common.eventbus.EventBus;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class QuestStatusCommand implements CommandHolder {

    private final EventBus eventBus;
    private final QuestStatusService service;

    @Override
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
            service.updateStatus(player.getUniqueId(), quest, questStatus);
        } catch (IllegalArgumentException e) {
            player.sendRichMessage("Illegal quest status");
        }
        return Command.SINGLE_SUCCESS;
    }
}