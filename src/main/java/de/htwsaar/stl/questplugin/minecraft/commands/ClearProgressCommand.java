package de.htwsaar.stl.questplugin.minecraft.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClearProgressCommand implements CommandHolder {

    private final QuestProgressDao progressDao;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("clear-progress")
                .executes(this::deleteProgress)
                .build();
    }

    public int deleteProgress(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player)) {
            return 0;
        }

//        progressDao.empty();
        return Command.SINGLE_SUCCESS;
    }
}