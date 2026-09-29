package de.htwsaar.stl.adventara.bukkit.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public interface CommandHolder {

    LiteralCommandNode<CommandSourceStack> createCommand();
}
