package de.htwsaar.stl.adventara.bukkit.gui.hub;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import de.htwsaar.stl.adventara.bukkit.gui.GuidanceSidebarControl;
import de.htwsaar.stl.adventara.bukkit.gui.GuidanceSidebarTexts;
import de.htwsaar.stl.adventara.bukkit.gui.MenuFeedback;
import de.htwsaar.stl.adventara.bukkit.gui.MenuNavigator;
import de.htwsaar.stl.adventara.bukkit.gui.MenuTarget;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** {@code /adventara} (aliases {@code /menu}, {@code /journal}) opens the hub. */
@Component
@RequiredArgsConstructor
public class HubCommand implements CommandHolder {

    private final MenuNavigator navigator;
    private final PlatformTaskScheduler taskScheduler;
    private final GuidanceSidebarControl sidebarControl;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("adventara")
                .executes(this::openHub)
                .then(Commands.literal("sidebar")
                        .then(Commands.literal("on").executes(context -> setSidebar(context, true)))
                        .then(Commands.literal("off").executes(context -> setSidebar(context, false))))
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

    private int setSidebar(CommandContext<CommandSourceStack> context, boolean enabled) {
        if (!(context.getSource().getSender() instanceof Player player)) {
            return 0;
        }
        UUID playerId = player.getUniqueId();
        taskScheduler.executeForPlayer(playerId, () -> {
            if (Bukkit.getPlayer(playerId) != player) {
                return;
            }
            sidebarControl.setEnabled(player, enabled);
            if (enabled) {
                MenuFeedback.success(player, GuidanceSidebarTexts.ENABLED);
            } else {
                MenuFeedback.info(player, GuidanceSidebarTexts.DISABLED);
            }
        });
        return Command.SINGLE_SUCCESS;
    }
}
