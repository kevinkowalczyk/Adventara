package de.htwsaar.stl.adventara.achievement.bukkit;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementCommand implements CommandHolder {

    private final AchievementGui achievementGui;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("achievements")
                .executes(this::openMenu)
                .build();
    }

    public int openMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            return 0;
        }

        achievementGui.open(player.getUniqueId());

        return Command.SINGLE_SUCCESS;

    }
}