package io.github.kevinkowalczyk.adventara.bukkit.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;

public interface CommandHolder {

    LiteralCommandNode<CommandSourceStack> createCommand();

    /** @return further labels that run the same command */
    default Collection<String> aliases() {
        return List.of();
    }
}
