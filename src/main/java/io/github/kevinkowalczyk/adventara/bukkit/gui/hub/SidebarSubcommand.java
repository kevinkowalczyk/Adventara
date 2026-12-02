package io.github.kevinkowalczyk.adventara.bukkit.gui.hub;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraSubcommand;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarTexts;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.UUID;
import java.util.function.UnaryOperator;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.springframework.stereotype.Component;

/** {@code /adventara sidebar on|off|toggle}: the story part of the sidebar, stored per player. */
@Component
@RequiredArgsConstructor
public class SidebarSubcommand implements AdventaraSubcommand {

    private final PlatformTaskScheduler taskScheduler;
    private final GuidanceSidebarControl sidebarControl;
    private final MenuFeedback feedback;

    @Override
    public Scope scope() {
        return Scope.PLAYER;
    }

    @Override
    public String usage() {
        return "sidebar <on|off|toggle> – show or hide your story on the sidebar";
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("sidebar")
                .executes(context -> CommandReplies.usage(context.getSource().getSender(),
                        "/adventara sidebar <on|off|toggle>"))
                .then(Commands.literal("on").executes(context -> set(context, current -> true)))
                .then(Commands.literal("off").executes(context -> set(context, current -> false)))
                .then(Commands.literal("toggle").executes(context -> set(context, current -> !current)));
    }

    private int set(CommandContext<CommandSourceStack> context, UnaryOperator<Boolean> change) {
        return CommandReplies.requirePlayer(context.getSource()).map(player -> {
            UUID playerId = player.getUniqueId();
            taskScheduler.executeForPlayer(playerId, () -> {
                if (Bukkit.getPlayer(playerId) != player) {
                    return;
                }
                boolean enabled = change.apply(sidebarControl.enabled(player));
                sidebarControl.setEnabled(player, enabled);
                if (enabled) {
                    feedback.success(player, GuidanceSidebarTexts.ENABLED);
                } else {
                    feedback.info(player, GuidanceSidebarTexts.DISABLED);
                }
            });
            return Command.SINGLE_SUCCESS;
        }).orElse(0);
    }
}
