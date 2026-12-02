package io.github.kevinkowalczyk.adventara.skills.bukkit.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandHolder;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationOutcome;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationResult;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityActivationUseCase;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** {@code /ability <ability>}: activates an unlocked active ability, e.g. {@code /ability tree_feller}. */
@Component
@RequiredArgsConstructor
public class AbilityCommand implements CommandHolder {

    private final AbilityActivationUseCase activation;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("ability")
                .executes(context -> CommandReplies.usage(context.getSource().getSender(), "/ability <ability>"))
                .then(Commands.argument("ability", StringArgumentType.word())
                        .suggests((context, builder) -> CommandReplies.suggest(builder,
                                activation.activatableAbilities().stream()
                                        .map(type -> type.name().toLowerCase(Locale.ROOT)).toList()))
                        .executes(this::activate))
                .build();
    }

    private int activate(CommandContext<CommandSourceStack> context) {
        Optional<Player> executor = CommandReplies.requirePlayer(context.getSource());
        if (executor.isEmpty()) {
            return 0;
        }
        Player player = executor.get();
        String raw = StringArgumentType.getString(context, "ability");
        Optional<AbilityType> ability = Arrays.stream(AbilityType.values())
                .filter(type -> type.name().equals(raw.toUpperCase(Locale.ROOT)))
                .findFirst();
        if (ability.isEmpty()) {
            CommandReplies.error(player, "Unknown ability " + raw + ".");
            return 0;
        }
        String name = GuiTextFormat.formatEnumName(ability.get().name());
        ActivationOutcome outcome = activation.activate(player.getUniqueId(), ability.get());
        switch (outcome.result()) {
            case ACTIVATED -> CommandReplies.success(player, name + " activated.");
            case ABILITY_NOT_FOUND -> CommandReplies.error(player, name + " cannot be activated.");
            case LOCKED -> CommandReplies.error(player, name + " is not unlocked at your level yet.");
            case ON_COOLDOWN -> CommandReplies.error(player, name + " is ready again in "
                    + formatDuration(outcome.remainingCooldown().toSeconds()) + ".");
        }
        return outcome.result() == ActivationResult.ACTIVATED
                ? Command.SINGLE_SUCCESS : 0;
    }

    private static String formatDuration(long seconds) {
        return seconds < 60 ? seconds + "s" : "%d:%02d".formatted(seconds / 60, seconds % 60);
    }
}
