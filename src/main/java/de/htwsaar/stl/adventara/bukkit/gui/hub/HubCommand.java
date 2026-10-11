package de.htwsaar.stl.adventara.bukkit.gui.hub;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import de.htwsaar.stl.adventara.bukkit.gui.MenuNavigator;
import de.htwsaar.stl.adventara.bukkit.gui.MenuTarget;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** {@code /adventara} (aliases {@code /menu}, {@code /journal}) opens the hub. */
@Component
@RequiredArgsConstructor
public class HubCommand implements CommandHolder {

    private final MenuNavigator navigator;
    private final PlatformTaskScheduler taskScheduler;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("adventara")
                .executes(this::openHub)
                .build();
    }

    @Override
    public Collection<String> aliases() {
        return List.of("menu", "journal");
    }

    private int openHub(CommandContext<CommandSourceStack> context) {
        if (!(context.getSource().getSender() instanceof Player player)) {
            return 0;
        }
        UUID playerId = player.getUniqueId();
        taskScheduler.executeForPlayer(playerId, () -> navigator.open(playerId, MenuTarget.HUB));
        return Command.SINGLE_SUCCESS;
    }
}
