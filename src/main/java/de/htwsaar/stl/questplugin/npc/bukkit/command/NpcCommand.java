package de.htwsaar.stl.questplugin.npc.bukkit.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.springframework.stereotype.Component;

@Component
public class NpcCommand implements CommandHolder {

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("npc")
                .requires(source -> source.getSender().hasPermission("adventara.npc.create"))
                .then(Commands.literal("create")
                                .then(Commands.argument("name", StringArgumentType.word())
                                                .executes(this::spawnNpc)
                                )
                )
                .build();
    }

    private int spawnNpc(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getSender() instanceof Player player)) {
            ctx.getSource().getSender().sendRichMessage("<red>Only players can create NPCs.");
            return 0;
        }

        String name = ctx.getArgument("name", String.class);

        Villager npc = (Villager) player.getWorld()
                .spawnEntity(
                        player.getLocation(),
                        EntityType.VILLAGER
                );

        npc.customName(
                net.kyori.adventure.text.Component.text(name)
        );

        npc.setCustomNameVisible(true);
        npc.setAI(false);
        npc.setInvulnerable(true);
        npc.setCollidable(false);

        player.sendMessage(
                net.kyori.adventure.text.Component.text(
                        "NPC " + name + " created!"
                )
        );

        return Command.SINGLE_SUCCESS;
    }
}
