package de.htwsaar.stl.questplugin.minecraft.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public interface CommandHolder {

    LiteralCommandNode<CommandSourceStack> createCommand();
}
